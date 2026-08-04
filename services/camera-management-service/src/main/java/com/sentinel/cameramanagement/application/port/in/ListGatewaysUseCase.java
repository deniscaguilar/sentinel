package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Gateway;

public interface ListGatewaysUseCase {

    PagedResult<Gateway> listGateways(int page, int size);
}
