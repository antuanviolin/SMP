(ns project.core
  (:gen-class)
  (:require [example.app :as app]
            [example.java-demo :as j]))

(defn -main [& args]
  (case (first args)
    "app"  (app/demo!)
    "java" (j/demo!)
    ;; по умолчанию — оба
    (do
      (println "Usage: lein run app|java")
      (println "Running both...")
      (app/demo!)
      (j/demo!))))
