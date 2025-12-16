package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.prajwalkulkarni.hercomfortapp.databinding.ItemPaymentMethodBinding

class PaymentMethodAdapter(
    private val paymentMethods: List<PaymentMethod>,
    private val onPaymentMethodClick: (PaymentMethod) -> Unit
) : RecyclerView.Adapter<PaymentMethodAdapter.PaymentMethodViewHolder>() {

    inner class PaymentMethodViewHolder(private val binding: ItemPaymentMethodBinding) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(paymentMethod: PaymentMethod) {
            binding.paymentType.text = paymentMethod.type
            binding.paymentDetails.text = paymentMethod.getDisplayText()
            binding.paymentName.text = paymentMethod.name
            
            if (paymentMethod.isDefault) {
                binding.defaultBadge.visibility = View.VISIBLE
            } else {
                binding.defaultBadge.visibility = View.GONE
            }
            
            // Show external app indicator for UPI payments
            if (paymentMethod.type == "UPI") {
                binding.paymentType.text = "${paymentMethod.type} (External App)"
                binding.paymentType.setTextColor(itemView.context.getColor(R.color.primary))
                binding.externalAppIcon.visibility = View.VISIBLE
            } else {
                binding.paymentType.setTextColor(itemView.context.getColor(R.color.black))
                binding.externalAppIcon.visibility = View.GONE
            }
            
            binding.paymentCard.setOnClickListener {
                onPaymentMethodClick(paymentMethod)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PaymentMethodViewHolder {
        val binding = ItemPaymentMethodBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PaymentMethodViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PaymentMethodViewHolder, position: Int) {
        holder.bind(paymentMethods[position])
    }

    override fun getItemCount(): Int = paymentMethods.size
} 