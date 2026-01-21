# Clojure DI Container (Coursework)

## Features
- Bean configuration in Clojure
- Scopes: singleton, prototype
- Dependency injection:
    - by id (`di/ref`)
    - by type / Java interface (`di/by-type`)
    - by Clojure protocol (`di/by-protocol`)
- defrecord property injection (`:props`)
- Lifecycle callbacks:
    - Clojure protocol `di.core/ManagedLifecycle` (post-construct / pre-destroy)
    - Java annotations: `@Inject`, `@PostConstruct`, `@PreDestroy`

## Project structure
- `src/di` — container implementation
- `src/example` — demos
- `src-java/example` — Java classes for injection demo
- `test` — component tests

## Run
Run demos:
```bash
lein run app
lein run java
