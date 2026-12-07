package com.cms.interact.dto;

import java.util.List;
import javax.validation.constraints.*;
import lombok.Data;

@Data
public class InteractIdsDTO {
  @NotEmpty
  @Size(max = 100)
  private List<@NotNull @Positive Long> ids;
}
