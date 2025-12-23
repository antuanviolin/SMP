(ns core-3-1
  (:import (clojure.lang Counted)))

(defn heavy-even?
  [x]
  (Thread/sleep 5)
  (even? x))

(defn auto-block-size
  [coll]
  (let [cpus (.availableProcessors (Runtime/getRuntime))]
    (if (instance? Counted coll)
      (max 1 (quot (count coll) cpus))
      (* 10 cpus))))


(defn chunk-by-size
  [block-size coll]
  (when (<= block-size 0)
    (throw (ex-info "block-size must be positive" {:block-size block-size})))
  (when (seq coll)
    (let [block (take block-size coll)
          rest-elements (drop block-size coll)]
      (cons block (chunk-by-size block-size rest-elements)))))

(defn parallel-filter-blocksize
  ([pred coll]
   (let [bs (auto-block-size coll)]
     (parallel-filter-blocksize pred bs coll)))
  ([pred block-size coll]
   (->> (chunk-by-size block-size coll)
        (mapv (fn [block]
                (future
                  (let [tname (.getName (Thread/currentThread))]
                    (println tname))
                  (doall (filter pred block)))))
        (mapcat deref))))

(defn -main
  [& _]
  (try
    (let [data (vec (range 1000))]
      (println "Data size:" (count data))

      (time
        (println "seq  filter count ="
                 (count (doall (filter heavy-even? data)))))

      (time
        (println "para filter (auto) count ="
                 (count (parallel-filter-blocksize heavy-even? data)))))
    (finally
      (shutdown-agents))))
