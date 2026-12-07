package com.cms.interact.dto;

import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.*;
import lombok.Data;

@Data
public class SensitiveImportDTO {
  @NotEmpty
  @Size(max = 500)
  private List<@NotNull @Valid SensitiveSaveDTO> words;
}
