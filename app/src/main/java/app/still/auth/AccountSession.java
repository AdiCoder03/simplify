package app.still.auth;
/** Inference depends on this narrow session port, not Android credential storage. */
public interface AccountSession {
    String accessToken() throws Exception;
    String selectedModel();
    void selectModel(String model) throws Exception;
}
