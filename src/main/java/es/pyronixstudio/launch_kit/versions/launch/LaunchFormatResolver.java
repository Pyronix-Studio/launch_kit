package es.pyronixstudio.launch_kit.versions.launch;

public interface LaunchFormatResolver {
    boolean supports(LaunchContext context);

    void resolve(LaunchContext context);
}
