(defproject project "0.1.0-SNAPSHOT"
  :description "DI container coursework"
  :dependencies [[org.clojure/clojure "1.11.1"]
                 [javax.inject/javax.inject "1"]
                 [jakarta.annotation/jakarta.annotation-api "2.1.1"]]

  :java-source-paths ["src-java"]
  :source-paths ["src"]
  :test-paths ["test"]

  :plugins [[lein-codox "0.10.8"]]
  :codox {:metadata {:doc/format :markdown}}

  :main ^:skip-aot project.core
  :target-path "target/%s"
  :profiles {:uberjar {:aot :all
                       :jvm-opts ["-Dclojure.compiler.direct-linking=true"]}})
