package cn.fish.cloud.classbuddy.file.operate;

/**
 * 签名令牌无效：格式不合法、签名不符或已过期。
 */
public class LinkTokenException extends RuntimeException {

    public LinkTokenException(String message) {
        super(message);
    }
}
