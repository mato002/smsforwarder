package com.example.smsforwarder.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smsforwarder.R
import com.example.smsforwarder.data.model.OutboxListItem
import com.example.smsforwarder.model.DeliveryStatus
import com.google.android.material.button.MaterialButton

class OutboxAdapter(
	private val items: MutableList<OutboxListItem>,
	private val onDetails: (OutboxListItem) -> Unit,
	private val onRetry: (OutboxListItem) -> Unit,
	private val onCopy: (OutboxListItem) -> Unit,
	private val onDelete: (OutboxListItem) -> Unit
) : RecyclerView.Adapter<OutboxAdapter.VH>() {

	class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
		val primary: TextView = itemView.findViewById(R.id.txtPrimary)
		val secondary: TextView = itemView.findViewById(R.id.txtSecondary)
		val tertiary: TextView = itemView.findViewById(R.id.txtTertiary)
		val btnDetails: MaterialButton = itemView.findViewById(R.id.btnDetails)
		val btnRetry: MaterialButton = itemView.findViewById(R.id.btnRetry)
		val btnCopy: MaterialButton = itemView.findViewById(R.id.btnCopy)
		val btnDelete: MaterialButton = itemView.findViewById(R.id.btnDelete)
	}

	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
		val v = LayoutInflater.from(parent.context).inflate(R.layout.item_outbox, parent, false)
		return VH(v)
	}

	override fun onBindViewHolder(holder: VH, position: Int) {
		val item = items[position]
		holder.primary.text = "${item.receivedAt} • ${item.senderPhone}"
		holder.secondary.text = "Status: ${item.status} • Attempts: ${item.attemptCount}"
		val preview = item.rawMessage.replace("\n", " ").trim().take(140)
		holder.tertiary.text = if (!item.lastError.isNullOrBlank()) {
			"$preview\nError: ${item.lastError}"
		} else {
			preview
		}

		holder.btnDetails.setOnClickListener { onDetails(item) }
		holder.btnCopy.setOnClickListener { onCopy(item) }
		holder.btnDelete.setOnClickListener { onDelete(item) }

		// Retry makes sense for pending/retrying/failed; hide for sent.
		val canRetry = item.status != DeliveryStatus.SENT
		holder.btnRetry.visibility = if (canRetry) View.VISIBLE else View.GONE
		holder.btnRetry.setOnClickListener { onRetry(item) }
	}

	override fun getItemCount(): Int = items.size

	fun replaceAll(newItems: List<OutboxListItem>) {
		items.clear()
		items.addAll(newItems)
		notifyDataSetChanged()
	}
}
