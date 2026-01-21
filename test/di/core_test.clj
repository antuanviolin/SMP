(ns di.core_test
  (:require [clojure.test :refer :all]
            [di.core :as di]))

(defrecord A [b])
(defrecord B [])

(deftest singleton-vs-prototype
  (let [ctx (di/make-context
              [(di/bean {:id :b :scope :singleton :class di.core_test.B
                         :factory (fn [_] (->B))})
               (di/bean {:id :a :scope :prototype :class di.core_test.A
                         :factory (fn [_] (->A nil))
                         :props {:b (di/ref :b)}})])]
    (let [a1 (di/get-bean ctx :a)
          a2 (di/get-bean ctx :a)
          b1 (:b a1)
          b2 (:b a2)]
      (is (not (identical? a1 a2)) "prototype creates new instances")
      (is (identical? b1 b2) "singleton reused"))
    (di/close! ctx)))
