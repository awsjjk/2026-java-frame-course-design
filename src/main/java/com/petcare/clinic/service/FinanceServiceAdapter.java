package com.petcare.clinic.service;

import com.petcare.finance.model.dto.BillCreateRequest;
import com.petcare.finance.model.dto.BillItemDTO;
import com.petcare.finance.model.dto.ItemSnapshotDTO;
import com.petcare.finance.service.BillFacadeService;
import com.petcare.finance.service.InventoryFacadeService;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** B 模块调用 D 的适配器，仅依赖公开 Service，不访问 D 的 Mapper。 */
@Service
@Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
public class FinanceServiceAdapter implements ClinicFinancePort {
  private final InventoryFacadeService inventory;
  private final BillFacadeService bills;

  public FinanceServiceAdapter(InventoryFacadeService inventory, BillFacadeService bills) {
    this.inventory = inventory;
    this.bills = bills;
  }

  @Override
  public ItemSnapshot deductStockForPrescription(
      Long itemId, Integer quantity, Long emrId, Long operatorId) {
    ItemSnapshotDTO snapshot =
        inventory.deductStockForPrescription(itemId, quantity, emrId, operatorId);
    // 交由 B 服务统一转成业务错误并回滚，而不是在适配器中空指针。
    return snapshot == null
        ? null
        : new ItemSnapshot(snapshot.getItemName(), snapshot.getUnitPrice());
  }

  @Override
  public void createClinicBill(Long ownerId, Long emrId, List<Fee> details) {
    BillCreateRequest request = new BillCreateRequest();
    request.setOwnerId(ownerId);
    request.setBizType(1);
    request.setBizId(emrId);
    request.setItems(
        details.stream()
            .map(fee -> new BillItemDTO(fee.itemId, fee.feeName, fee.unitPrice, fee.quantity))
            .collect(Collectors.toList()));
    bills.createBill(request);
  }
}
