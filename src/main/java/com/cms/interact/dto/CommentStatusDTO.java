package com.cms.interact.dto;

import javax.validation.constraints.*;
import lombok.Data;

@Data
public class CommentStatusDTO {
  @NotNull
  @Min(0)
  @Max(1)
  private Integer status;
}
