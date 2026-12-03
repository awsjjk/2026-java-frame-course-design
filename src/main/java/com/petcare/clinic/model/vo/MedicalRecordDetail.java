package com.petcare.clinic.model.vo;

import com.petcare.clinic.model.entity.*;
import java.util.*;

public class MedicalRecordDetail extends MedicalRecord {
  private List<PrescriptionItem> prescriptions = new ArrayList<>();

  public List<PrescriptionItem> getPrescriptions() {
    return prescriptions;
  }

  public void setPrescriptions(List<PrescriptionItem> value) {
    prescriptions = value;
  }
}
