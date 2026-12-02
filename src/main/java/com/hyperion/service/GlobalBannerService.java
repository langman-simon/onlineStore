package com.hyperion.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.context.MessageSourceResolvable;

public interface GlobalBannerService {

    void success(HttpSession session, String messageCode, Object... arguments);

    void error(HttpSession session, String messageCode, Object... arguments);

    void error(HttpSession session, MessageSourceResolvable resolvable);

    void warning(HttpSession session, String messageCode, Object... arguments);

    void info(HttpSession session, String messageCode, Object... arguments);

}
