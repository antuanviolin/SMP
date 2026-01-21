(ns di.reflect
  (:import (java.lang.reflect Constructor Field Method)))

(defn- try-class [^String name]
  (try (Class/forName name) (catch Throwable _ nil)))

(def ^:private InjectAnn
  (or (try-class "javax.inject.Inject")
      (try-class "jakarta.inject.Inject")))

(def ^:private PostConstructAnn
  (or (try-class "javax.annotation.PostConstruct")
      (try-class "jakarta.annotation.PostConstruct")))

(def ^:private PreDestroyAnn
  (or (try-class "javax.annotation.PreDestroy")
      (try-class "jakarta.annotation.PreDestroy")))

(defn- annotated? [ann member]
  (and ann (.isAnnotationPresent member ann)))

(defn- pick-constructor [^Class cls]
  (let [ctors (vec (.getDeclaredConstructors cls))
        inject-ctors (filterv #(annotated? InjectAnn ^Constructor %) ctors)]
    (cond
      (and InjectAnn (= 1 (count inject-ctors))) (first inject-ctors)
      (and InjectAnn (> (count inject-ctors) 1))
      (throw (ex-info "Multiple @Inject constructors" {:class cls}))

      :else
      (or (first (filterv #(= 0 (alength (.getParameterTypes ^Constructor %))) ctors))
          (first ctors)))))

(defn- resolve-params [ctx ^"[Ljava.lang.Class;" param-types]
  (mapv (fn [^Class t]
          ;; лениво дергаем di.core/get-by-type через var, чтобы не было циклического require
          ((requiring-resolve 'di.core/get-by-type) ctx t))
        param-types))

(defn new-java-instance [ctx ^Class cls]
  (let [^Constructor ctor (pick-constructor cls)
        _ (.setAccessible ctor true)
        args (resolve-params ctx (.getParameterTypes ctor))]
    (.newInstance ctor (object-array args))))

(defn inject-java-members! [ctx obj]
  (when-not InjectAnn
    ;; если аннотации нет на classpath — просто ничего не делаем
    obj)
  (let [^Class cls (class obj)]
    ;; поля
    (doseq [^Field f (.getDeclaredFields cls)
            :when (annotated? InjectAnn f)]
      (.setAccessible f true)
      (let [dep ((requiring-resolve 'di.core/get-by-type) ctx (.getType f))]
        (.set f obj dep)))
    ;; методы
    (doseq [^Method m (.getDeclaredMethods cls)
            :when (annotated? InjectAnn m)]
      (.setAccessible m true)
      (let [args (resolve-params ctx (.getParameterTypes m))]
        (.invoke m obj (object-array args)))))
  obj)

(defn call-annotated-post-construct! [obj]
  (when PostConstructAnn
    (doseq [^Method m (.getDeclaredMethods (class obj))
            :when (annotated? PostConstructAnn m)]
      (.setAccessible m true)
      (when (pos? (alength (.getParameterTypes m)))
        (throw (ex-info "@PostConstruct method must be no-arg" {:method m})))
      (.invoke m obj (object-array 0))))
  obj)

(defn call-annotated-pre-destroy! [obj]
  (when PreDestroyAnn
    (doseq [^Method m (.getDeclaredMethods (class obj))
            :when (annotated? PreDestroyAnn m)]
      (.setAccessible m true)
      (when (pos? (alength (.getParameterTypes m)))
        (throw (ex-info "@PreDestroy method must be no-arg" {:method m})))
      (.invoke m obj (object-array 0))))
  obj)
