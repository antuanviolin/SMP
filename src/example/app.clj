(ns example.app
  (:require [di.core :as di]))

(defprotocol Clock
  (now-ms [this]))

(defrecord SystemClock []
  Clock
  (now-ms [_] (System/currentTimeMillis)))

(defrecord Service [clock prefix]
  di/ManagedLifecycle
  (post-construct [this]
    (println "Service post-construct, prefix =" (:prefix this))
    this)
  (pre-destroy [this]
    (println "Service pre-destroy")
    this))

(defn demo! []
  (let [ctx (di/make-context
              [(di/bean {:id :clock
                         :scope :singleton
                         :class example.app.SystemClock
                         :factory (fn [_] (->SystemClock))})

               (di/bean {:id :svc
                         :scope :singleton
                         :class example.app.Service
                         :factory (fn [_] (->Service nil nil))
                         :props {:clock (di/by-protocol #'Clock)
                                 :prefix "HELLO"}})])]
    (println "now =" (now-ms (:clock (di/get-bean ctx :svc))))
    (di/close! ctx)))
