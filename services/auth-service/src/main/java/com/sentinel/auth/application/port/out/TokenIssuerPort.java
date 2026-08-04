package com.sentinel.auth.application.port.out;

import com.sentinel.auth.domain.model.User;

public interface TokenIssuerPort {

    IssuedToken issueAccessToken(User user);
}
