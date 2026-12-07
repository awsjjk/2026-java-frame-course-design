package com.cms.interact.dto;

import javax.validation.constraints.*;
import lombok.Data;

@Data
public class SensitiveSaveDTO {
  @NotBlank
  @Size(max = 100)
  private String word;

  @Size(max = 20)
  private String replaceChar = "***";

  @NotNull
  @Min(1)
  @Max(2)
  private Integer strategy = 1;
}
