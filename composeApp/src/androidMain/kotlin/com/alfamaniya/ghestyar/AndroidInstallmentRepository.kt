package com.alfamaniya.ghestyar
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import com.alfamaniya.ghestyar.database.GhestYarDatabase
class AndroidInstallmentRepository(private val db:GhestYarDatabase):InstallmentRepository {
 override fun getPlans()=db.planQueries.selectPlans().executeAsList().map { PlanItem(it.id,it.title,it.bankName,it.accountIdentifier,it.firstDueDate,it.currencyCode,it.installmentCount) }
 override fun getInstallments(planId:String)=db.planQueries.selectInstallmentsForPlan(planId).executeAsList().map { InstallmentItem(it.id,it.planId,it.sequenceNumber,it.dueDate,it.amountMinor,it.isPaid!=0L) }
 override fun addPlan(plan:PlanItem, installments:List<InstallmentItem>) { db.transaction {
  db.planQueries.insertPlan(plan.id,plan.title,plan.bankName,plan.accountIdentifier,plan.firstDueDate,plan.currencyCode,plan.installmentCount,null)
  installments.forEach { db.planQueries.insertInstallment(it.id,it.planId,it.sequenceNumber,it.dueDate,it.amountMinor,if(it.isPaid) 1L else 0L) }
 } }
 override fun updateInstallment(item:InstallmentItem) { db.planQueries.updateInstallment(item.dueDate,item.amountMinor,if(item.isPaid) 1L else 0L,item.id) }
 override fun deleteInstallment(installmentId:String) { db.planQueries.deleteInstallment(installmentId) }
 override fun deletePlan(planId:String) { db.planQueries.deletePlan(planId) }
}
