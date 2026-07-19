package com.companion.server.music;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateMusicTrackRequest(
        @NotBlank(message = "歌曲名称不能为空") @Size(max = 128, message = "歌曲名称不能超过 128 个字符") String title,
        @NotBlank(message = "歌手不能为空") @Size(max = 128, message = "歌手不能超过 128 个字符") String artist,
        @Size(max = 128, message = "专辑名称不能超过 128 个字符") String album,
        @Size(max = 20000, message = "歌词不能超过 20000 个字符") String lyrics,
        @Min(value = 0, message = "歌曲时长不能小于 0") @Max(value = 86400, message = "歌曲时长不能超过 24 小时") Integer durationSeconds,
        @NotNull(message = "排序值不能为空") Integer sortOrder,
        @NotNull(message = "启用状态不能为空") Boolean enabled) {
}
