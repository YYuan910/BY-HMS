package com.bycd.platform.vo;

import lombok.Data;

@Data
public class BlacklistStatsVO {

    private long activeCount;
    private long monthAddedCount;
    private long releasedCount;
    private long totalCount;
}
