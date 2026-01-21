(ns di.java_inject_test
  (:require [clojure.test :refer :all]
            [di.core :as di])
  (:import (example JavaRepo JavaService)))

(deftest java-inject-and-lifecycle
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
      (is (.isInited svc))
      (is (= "pong:jdbc://db" (.call svc)))
      (di/close! ctx)
      (is (.isDestroyed svc)))))
