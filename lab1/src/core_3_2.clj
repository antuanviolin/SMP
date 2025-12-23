(ns core-3-2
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

(defn parallel-filter-lazy
  ([pred coll]
   (let [bs (auto-block-size coll)]
     (parallel-filter-lazy pred bs coll)))
  ([pred block-size coll]
   (when (<= block-size 0)
     (throw (ex-info "block-size must be positive" {:block-size block-size})))
   (let [chunks (partition-all block-size coll)]
     (mapcat identity
             (pmap #(doall (filter pred %)) chunks)))))


(defn -main
  [& _]
  (try
    (let [data (range 1000)
          auto-block (auto-block-size data)]
      (println "Data size:" (count data)
               ", auto block size:" auto-block)

      (time
        (println "seq  filter count ="
                 (count (doall (filter heavy-even? data)))))

      (time
        (println "para filter (auto block) count ="
                 (count (doall (parallel-filter-lazy heavy-even? data)))))

      (time
        (println "first 500 even numbers via parallel-filter-lazy over (range):"
                 (doall (take 500 (parallel-filter-lazy heavy-even? (range)))))))
    (finally
      (shutdown-agents))))
