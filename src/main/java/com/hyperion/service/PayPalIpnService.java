package com.hyperion.service;

import java.io.IOException;

public interface PayPalIpnService {
        void process(byte[] rawBody)
            throws IOException, InterruptedException;
}
