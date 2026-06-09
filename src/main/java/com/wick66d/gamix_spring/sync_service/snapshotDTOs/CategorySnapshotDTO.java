package com.wick66d.gamix_spring.sync_service.snapshotDTOs;

import com.wick66d.gamix_spring.global_enums.CategoryType;

public record CategorySnapshotDTO(Long id,
                                  String name,
                                  CategoryType categoryType)
{
}
