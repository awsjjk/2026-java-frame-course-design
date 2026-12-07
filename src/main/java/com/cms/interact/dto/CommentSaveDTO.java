package com.cms.interact.dto;

import javax.validation.constraints.*;
import lombok.Data;

@Data
public class CommentSaveDTO {
  @NotNull @Positive private Long articleId;
  @PositiveOrZero private Long parentId = 0L;

  @NotBlank
  @Size(max = 50)
  private String nickname;

  @NotBlank
  @Size(max = 1000)
  private String content;
}
