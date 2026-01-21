package example;

import javax.inject.Inject;

public class JavaRepo implements Repo {
    public String url;

    @Inject
    public JavaRepo() {}

    @Override
    public String ping() {
        return "pong:" + url;
    }
}
