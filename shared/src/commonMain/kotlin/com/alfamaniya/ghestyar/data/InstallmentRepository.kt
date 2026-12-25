package com.alfamaniya.ghestyar.data

data class PlanItem(val id:String,val title:String,val bankName:String?,val accountIdentifier:String?,val firstDueDate:String,val currencyCode:String,val installmentCount:Long?)
data class InstallmentItem(val id:String,val planId:String,val sequenceNumber:Long,val dueDate:String,val amountMinor:Long,val isPaid:Boolean)
interface InstallmentRepository {
 fun getPlans():List<PlanItem>
 fun getInstallments(planId:String):List<InstallmentItem>
 fun addPlan(plan:PlanItem, installments:List<InstallmentItem>)
 fun updateInstallment(item:InstallmentItem)
 fun deleteInstallment(installmentId:String)
 fun deletePlan(planId:String)
}
