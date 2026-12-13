package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

@Validated
@Schema(description = "角色权限重绑请求")
public class RolePermissionsRequest {

    @NotNull
    @Schema(description = "新的权限 ID 列表，空列表表示清空权限", example = "[1, 2]")
    private List<@NotNull @Positive Long> permIds;

    public List<Long> getPermIds() { return permIds; }
    public void setPermIds(List<Long> permIds) { this.permIds = permIds; }
}
