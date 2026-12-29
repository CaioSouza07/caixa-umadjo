package com.umadjo.api.domain.canteen.repository;

import com.umadjo.api.domain.canteen.entity.FiadoStatus;

public interface StatusTotal {

    FiadoStatus getStatus();

    long getAmountCents();
}
