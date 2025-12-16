package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.prajwalkulkarni.hercomfortapp.databinding.ItemOrderBinding
import java.text.SimpleDateFormat
import java.util.*

class OrderAdapter(
    private val orders: List<Order>,
    private val onOrderClick: (Order) -> Unit
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    inner class OrderViewHolder(private val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(order: Order) {
            // Set order number
            binding.orderNumber.text = order.orderNumber
            
            // Set order items with better formatting
            binding.orderItems.text = formatOrderItems(order.items)
            
            // Set order amount with currency symbol
            binding.orderAmount.text = "₹${order.totalAmount}"
            
            // Set order status with color coding
            binding.orderStatus.text = order.status
            val statusColor = when (order.status) {
                "Delivered" -> R.color.successGreen
                "Out for Delivery" -> R.color.infoBlue
                "Packed" -> R.color.warningYellow
                "Ordered" -> R.color.primaryPink
                "Cancelled" -> R.color.errorRed
                else -> R.color.black
            }
            binding.orderStatus.setTextColor(binding.root.context.getColor(statusColor))
            
            // Set order time with better formatting
            binding.orderTime.text = "Ordered on ${formatOrderTime(order.orderTime)}"
            
            // Set expected delivery with better formatting
            binding.expectedDelivery.text = "Expected: ${formatExpectedDelivery(order.expectedDelivery)}"
            
            // Set order image (placeholder for now)
            binding.orderImage.setImageResource(getOrderImageResource(order.items))
            
            // Show progress indicator for active orders
            if (order.status in listOf("Ordered", "Packed", "Out for Delivery")) {
                binding.progressIndicator.visibility = View.VISIBLE
                val progress = when (order.status) {
                    "Ordered" -> 25
                    "Packed" -> 50
                    "Out for Delivery" -> 75
                    else -> 0
                }
                binding.progressText.text = "$progress% Complete"
            } else {
                binding.progressIndicator.visibility = View.GONE
            }
            
            // Set click listeners
            binding.orderCard.setOnClickListener {
                onOrderClick(order)
            }
            
            binding.trackButton.setOnClickListener {
                binding.trackButton.text = "Tracking..."
                Toast.makeText(
                    binding.root.context,
                    "Your order ${order.orderNumber} is ${order.status}. Expected delivery: ${order.expectedDelivery}",
                    Toast.LENGTH_LONG
                ).show()
                // Reset button text after a delay
                binding.trackButton.postDelayed({
                    binding.trackButton.text = "Track Order"
                }, 2000)
            }
            
            binding.viewDetailsButton.setOnClickListener {
                showOrderDetails(order)
            }
        }
        
        private fun formatOrderItems(items: String): String {
            return if (items.length > 50) {
                items.substring(0, 47) + "..."
            } else {
                items
            }
        }
        
        private fun formatOrderTime(time: String): String {
            return try {
                // Check if the time is already formatted (contains "at")
                if (time.contains(" at ")) {
                    return time
                }
                
                // Try to parse different date formats
                val formats = listOf(
                    "yyyy-MM-dd HH:mm:ss",
                    "EEE MMM dd HH:mm:ss zzz yyyy",
                    "MMM dd, yyyy 'at' hh:mm a"
                )
                
                for (format in formats) {
                    try {
                        val inputFormat = SimpleDateFormat(format, Locale.getDefault())
                        val outputFormat = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault())
                        val date = inputFormat.parse(time)
                        if (date != null) {
                            return outputFormat.format(date)
                        }
                    } catch (e: Exception) {
                        continue
                    }
                }
                
                // If all parsing fails, return the original string
                time
            } catch (e: Exception) {
                time // Return original if parsing fails
            }
        }
        
        private fun formatExpectedDelivery(delivery: String): String {
            return try {
                // Check if delivery is already a simple string like "10 minutes"
                if (delivery.contains("minutes") || delivery.contains("hours") || delivery.contains("days")) {
                    return delivery
                }
                
                // Try to parse different date formats
                val formats = listOf(
                    "yyyy-MM-dd HH:mm:ss",
                    "EEE MMM dd HH:mm:ss zzz yyyy",
                    "MMM dd, yyyy 'at' hh:mm a"
                )
                
                for (format in formats) {
                    try {
                        val inputFormat = SimpleDateFormat(format, Locale.getDefault())
                        val outputFormat = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault())
                        val date = inputFormat.parse(delivery)
                        if (date != null) {
                            val today = Calendar.getInstance()
                            val deliveryDate = Calendar.getInstance().apply { time = date }
                            
                            return when {
                                deliveryDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                                deliveryDate.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) -> {
                                    "Today, ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(date)}"
                                }
                                deliveryDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                                deliveryDate.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) + 1 -> {
                                    "Tomorrow, ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(date)}"
                                }
                                else -> {
                                    outputFormat.format(date)
                                }
                            }
                        }
                    } catch (e: Exception) {
                        continue
                    }
                }
                
                // If all parsing fails, return the original string
                delivery
            } catch (e: Exception) {
                delivery // Return original if parsing fails
            }
        }
        
        private fun getOrderImageResource(items: String): Int {
            return when {
                items.contains("pad", ignoreCase = true) -> android.R.drawable.ic_menu_send
                items.contains("tampon", ignoreCase = true) -> android.R.drawable.ic_menu_send
                items.contains("cup", ignoreCase = true) -> android.R.drawable.ic_menu_send
                else -> android.R.drawable.ic_menu_send
            }
        }
        
        private fun showOrderDetails(order: Order) {
            val details = """
                Order Details:
                
                Order Number: ${order.orderNumber}
                Items: ${order.items}
                Total Amount: ₹${order.totalAmount}
                Status: ${order.status}
                Order Time: ${formatOrderTime(order.orderTime)}
                Expected Delivery: ${formatExpectedDelivery(order.expectedDelivery)}
                ${if (order.deliveryPartner.isNotEmpty()) "Delivery Partner: ${order.deliveryPartner}" else ""}
                ${if (order.vehicleNumber.isNotEmpty()) "Vehicle Number: ${order.vehicleNumber}" else ""}
            """.trimIndent()
            
            Toast.makeText(binding.root.context, details, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(orders[position])
    }

    override fun getItemCount(): Int = orders.size
} 