(ns example.java-demo
  (:require [di.core :as di])
  (:import (example JavaRepo JavaService)))

(defn demo! []
  (let [ctx (di/make-context
              [(di/bean {:id :repo
                         :scope :singleton
                         :class example.JavaRepo
                         :post-construct-fn (fn [^JavaRepo r]
                                              (set! (.url r) "jdbc://db")
                                              r)})

               (di/bean {:id :svc
                         :scope :singleton
                         :class example.JavaService})])]
    (let [^JavaService svc (di/get-bean ctx :svc)]
      (println "inited? " (.isInited svc))
      (println "call: " (.call svc))
      (di/close! ctx)
      (println "destroyed? " (.isDestroyed svc)))))
