package cn.fish.cloud.classbuddy.common.cryptography;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 非对称密钥对。
 */
@Getter
@Setter
@AllArgsConstructor
public class KeyPair {

    /**
     * 公钥
     */
    private String publicKey;

    /**
     * 私钥
     */
    private String privateKey;
}
