(ns di.protocol_inject_test
  (:require [clojure.test :refer :all]
            [di.core :as di]))

(defprotocol Pinger
  (ping [this]))

(defrecord PingerImpl []
  Pinger
  (ping [_] :pong))

(defrecord UsesPinger [p])

(deftest inject-by-protocol
  (let [ctx (di/make-context
              [(di/bean {:id :p
                         :scope :singleton
                         :class di.protocol_inject_test.PingerImpl
                         :factory (fn [_] (->PingerImpl))})

               (di/bean {:id :u
                         :scope :singleton
                         :class di.protocol_inject_test.UsesPinger
                         :factory (fn [_] (->UsesPinger nil))
                         :props {:p (di/by-protocol #'Pinger)}})])]
    (let [u (di/get-bean ctx :u)]
      (is (= :pong (ping (:p u)))))
    (di/close! ctx)))
