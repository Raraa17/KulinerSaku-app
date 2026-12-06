package com.example.tugasweek12

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.tugasweek12.model.CulinarySpot
import java.util.Locale

class CulinaryAdapter(
    private val spots: List<CulinarySpot>,
    private val onDetailClick: (CulinarySpot) -> Unit,
    private val onRouteClick: (CulinarySpot) -> Unit
) : RecyclerView.Adapter<CulinaryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvSpotSourceBadge: TextView = view.findViewById(R.id.tvSpotSourceBadge)
        val tvSpotName: TextView = view.findViewById(R.id.tvSpotName)
        val tvSpotCategoryPrice: TextView = view.findViewById(R.id.tvSpotCategoryPrice)
        val tvSpotDistance: TextView = view.findViewById(R.id.tvSpotDistance)
        val tvSpotMenuPreview: TextView = view.findViewById(R.id.tvSpotMenuPreview)
        val btnDetail: Button = view.findViewById(R.id.btnDetail)
        val btnRoute: Button = view.findViewById(R.id.btnRoute)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_culinary, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val spot = spots[position]
        holder.tvSpotName.text = spot.name
        holder.tvSpotCategoryPrice.text = "${spot.category} • ${spot.priceRange}"

        if (spot.isRealtimeOsm) {
            holder.tvSpotSourceBadge.text = "OSM Real-Time"
            holder.tvSpotSourceBadge.setBackgroundResource(R.drawable.bg_badge_accent)
        } else {
            holder.tvSpotSourceBadge.text = "Kurasi ITS"
            holder.tvSpotSourceBadge.setBackgroundResource(R.drawable.bg_badge_primary)
        }

        if (spot.distanceMeters >= 0f) {
            val distText = if (spot.distanceMeters < 1000f) {
                "${spot.distanceMeters.toInt()} m dari Anda"
            } else {
                String.format(Locale.getDefault(), "%.2f km dari Anda", spot.distanceMeters / 1000.0)
            }
            holder.tvSpotDistance.text = distText
        } else {
            holder.tvSpotDistance.text = "Menghitung jarak..."
        }

        if (spot.menuList.isNotEmpty()) {
            val preview = spot.menuList.take(3).joinToString("\n") { "• ${it.name} — ${it.price}" }
            holder.tvSpotMenuPreview.text = preview
        } else {
            holder.tvSpotMenuPreview.text = "• Aneka menu di lokasi — ${spot.priceRange}"
        }

        holder.btnDetail.setOnClickListener { onDetailClick(spot) }
        holder.btnRoute.setOnClickListener { onRouteClick(spot) }
    }

    override fun getItemCount() = spots.size
}
