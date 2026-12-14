package es.pyronixstudio.gamerunner.versions.launch;

public interface LaunchFormatResolver {
    boolean supports(LaunchContext context);

    void resolve(LaunchContext context);
}
