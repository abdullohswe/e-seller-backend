package uz.sellerbot.uzum;

public class UzumApiException extends RuntimeException {
    private final int status;

    public UzumApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() { return status; }

    /** 401/403/404 "Token not found" all mean the token is wrong. */
    public boolean isBadToken() {
        return status == 401 || status == 403 || status == 404;
    }
}
