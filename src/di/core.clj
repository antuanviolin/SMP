(ns di.core
  (:refer-clojure :exclude [ref bean])
  (:require [clojure.string :as str]
            [di.reflect :as j])
  (:import (clojure.lang IRecord RT)))


;; --- refs (описатели зависимостей) ---

(defrecord Ref [id])
(defrecord TypeRef [^Class cls])

(defn ref [id] (->Ref id))
(defn by-type [^Class cls] (->TypeRef cls))


(defn- class-for-name [^String n]
  (RT/classForName n))

(defn- protocol-iface-name [pvar]
  (let [m (meta pvar)
        on (:on-interface m)]
    (if on
      (str on)
      (str (ns-name (:ns m)) "."
           (clojure.lang.Compiler/munge (str (:name m)))))))


(defn by-protocol [protocol-var]
  (let [pvar (if (var? protocol-var) protocol-var (resolve protocol-var))
        iface-name (protocol-iface-name pvar)]
    (by-type (class-for-name iface-name))))

;; --- lifecycle protocol (Clojure-side) ---

(defprotocol ManagedLifecycle
  (post-construct [this] "Called after injections")
  (pre-destroy [this] "Called on context close (singletons)"))

;; --- bean definition ---

(defn bean
  "Создаёт описание бина.
   Минимум: :id :scope :class и либо :factory, либо контейнер попробует Java-конструктор."
  [{:keys [id scope class factory props post-construct-fn pre-destroy-fn primary provides] :as m}]
  (when-not id (throw (ex-info "Bean must have :id" m)))
  (when-not scope (throw (ex-info "Bean must have :scope (:singleton|:prototype)" m)))
  (when-not class (throw (ex-info "Bean must have :class" m)))
  (merge {:props {} :provides [] :primary false} m))

(defrecord Context [defs singletons destroy-order])

(declare get-bean)

(def ^:dynamic *resolving* [])

(defn- ensure-no-cycle! [id]
  (when (some #{id} *resolving*)
    (throw (ex-info "Cyclic dependency detected"
                    {:cycle (conj *resolving* id)}))))

(defn make-context
  "defs: seq of bean-maps (via (bean {...}) or plain maps with same keys)"
  [defs]
  (let [defs* (into {} (map (fn [d]
                              (let [bd (bean d)]
                                [(:id bd) bd]))
                            defs))]
    (->Context defs* (atom {}) (atom []))))

(defn- candidates-by-type [^Context ctx ^Class t]
  (for [[id {:keys [class provides primary]}] (:defs ctx)
        :let [direct? (and class (.isAssignableFrom t ^Class class))
              provides? (some #(= t %) provides)]
        :when (or direct? provides?)]
    {:id id :primary (boolean primary)}))

(defn get-by-type
  "Возвращает бин, который реализует/расширяет данный тип/интерфейс.
   Если кандидатов > 1 — требует :primary=true ровно у одного."
  [^Context ctx ^Class t]
  (let [cands (vec (candidates-by-type ctx t))]
    (cond
      (empty? cands)
      (throw (ex-info "No bean for type" {:type t}))

      (= 1 (count cands))
      (get-bean ctx (:id (first cands)))

      :else
      (let [prim (filter :primary cands)]
        (if (= 1 (count prim))
          (get-bean ctx (:id (first prim)))
          (throw (ex-info "Multiple beans for type; mark one :primary true"
                          {:type t :candidates (mapv :id cands)})))))))

(defn- resolve-dep [^Context ctx v]
  (cond
    (instance? di.core.Ref v) (get-bean ctx (:id v))
    (instance? di.core.TypeRef v) (get-by-type ctx (:cls v))
    :else v))

(defn- inject-props
  "Инъекция properties для Clojure records (immutable): assoc возвращает новый record."
  [instance props ctx]
  (reduce-kv (fn [acc k v] (assoc acc k (resolve-dep ctx v)))
             instance
             props))

(defn- call-post-construct! [bean-def instance]
  (cond
    (ifn? (:post-construct-fn bean-def))
    ((:post-construct-fn bean-def) instance)

    (satisfies? ManagedLifecycle instance)
    (post-construct instance)

    :else
    (j/call-annotated-post-construct! instance))
  instance)

(defn- destroy-fn [bean-def instance]
  (fn []
    (cond
      (ifn? (:pre-destroy-fn bean-def))
      ((:pre-destroy-fn bean-def) instance)

      (satisfies? ManagedLifecycle instance)
      (pre-destroy instance)

      :else
      (j/call-annotated-pre-destroy! instance))))

(defn- create-instance
  [^Context ctx {:keys [class factory props] :as bean-def}]
  ;; 1) create
  (let [raw (cond
              (ifn? factory) (factory ctx)
              :else (j/new-java-instance ctx class))
        ;; 2) inject (records via props, java via @Inject)
        inst (cond
               (instance? IRecord raw) (inject-props raw props ctx)
               :else (do (j/inject-java-members! ctx raw)
                         raw))]
    ;; 3) lifecycle init
    (call-post-construct! bean-def inst)))

(defn get-bean [^Context ctx id]
  (ensure-no-cycle! id)
  (let [{:keys [scope] :as bd} (get (:defs ctx) id)]
    (when-not bd
      (throw (ex-info "Unknown bean id" {:id id})))
    (case scope
      :singleton
      (or (get @(:singletons ctx) id)
          (binding [*resolving* (conj *resolving* id)]
            (let [inst (create-instance ctx bd)]
              (swap! (:singletons ctx) assoc id inst)
              (swap! (:destroy-order ctx) conj (destroy-fn bd inst))
              inst)))

      :prototype
      (binding [*resolving* (conj *resolving* id)]
        (create-instance ctx bd))

      (throw (ex-info "Unknown scope" {:id id :scope scope})))))

(defn close!
  "Вызывает pre-destroy для singleton в обратном порядке создания."
  [^Context ctx]
  (doseq [f (reverse @(:destroy-order ctx))]
    (try (f) (catch Throwable _)))
  (reset! (:destroy-order ctx) [])
  (reset! (:singletons ctx) {})
  :closed)
