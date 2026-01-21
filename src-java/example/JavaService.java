package example;

import javax.inject.Inject;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

public class JavaService {

    @Inject
    public Repo repo; // field injection через интерфейс

    private boolean inited = false;
    private boolean destroyed = false;

    public JavaService() {}

    public String call() {
        return repo.ping();
    }

    @PostConstruct
    private void init() {
        inited = true;
    }

    @PreDestroy
    private void shutdown() {
        destroyed = true;
    }

    public boolean isInited() { return inited; }
    public boolean isDestroyed() { return destroyed; }
}
