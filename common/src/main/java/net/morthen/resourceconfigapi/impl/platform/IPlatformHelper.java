package net.morthen.resourceconfigapi.impl.platform;

import java.nio.file.Path;

public interface IPlatformHelper {
    Path getConfigDir();

    /** @return true when running in the development environment, not from a built jar */
    boolean isDevelopmentEnvironment();
}
