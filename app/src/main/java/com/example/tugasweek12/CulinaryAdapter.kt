package com.example.tugasweek12

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.tugasweek12.model.CulinarySpot
import java.util.Locale

class CulinaryAdapter(
    private var spots: List<CulinarySpot>,
    private val onDetailClick: (CulinarySpot) -> Unit,
    private val onRouteClick: (CulinarySpot) -> Unit
) : RecyclerView.Adapter<CulinaryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvSpotSourceBadge: TextView = view.findViewById(R.id.tvSpotSourceBadge)
        val tvSpotDistance: TextView = view.findViewById(R.id.tvSpotDistance)
        val tvSpotPriceRange: TextView = view.findViewById(R.id.tvSpotPriceRange)
        val tvSpotName: TextView = view.findViewById(R.id.tvSpotName)
        val tvSpotCategoryPrice: TextView = view.findViewById(R.id.tvSpotCategoryPrice)
        val rowMenu1: LinearLayout = view.findViewById(R.id.rowMenu1)
        val tvMenu1Name: TextView = view.findViewById(R.id.tvMenu1Name)
        val tvMenu1Price: TextView = view.findViewById(R.id.tvMenu1Price)
        val rowMenu2: LinearLayout = view.findViewById(R.id.rowMenu2)
        val tvMenu2Name: TextView = view.findViewById(R.id.tvMenu2Name)
        val tvMenu2Price: TextView = view.findViewById(R.id.tvMenu2Price)
        val rowMenu3: LinearLayout = view.findViewById(R.id.rowMenu3)
        val tvMenu3Name: TextView = view.findViewById(R.id.tvMenu3Name)
        val tvMenu3Price: TextView = view.findViewById(R.id.tvMenu3Price)
        val btnDetail: Button = view.findViewById(R.id.btnDetail)
        val btnRoute: Button = view.findViewById(R.id.btnRoute)
    }

    fun submitList(updatedSpots: List<CulinarySpot>) {
        spots = updatedSpots
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_culinary, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val spot = spots[position]
        holder.tvSpotName.text = spot.name
        holder.tvSpotCategoryPrice.text = spot.address
        holder.tvSpotPriceRange.text = spot.priceRange

        if (spot.isRealtimeOsm) {
            holder.tvSpotSourceBadge.text = spot.category
            holder.tvSpotSourceBadge.setBackgroundResource(R.drawable.bg_badge_accent)
        } else {
            holder.tvSpotSourceBadge.text = spot.category
            holder.tvSpotSourceBadge.setBackgroundResource(R.drawable.bg_badge_primary)
        }

        if (spot.distanceMeters >= 0f) {
            val distText = if (spot.distanceMeters < 1000f) {
                "${spot.distanceMeters.toInt()} m"
            } else {
                String.format(Locale.getDefault(), "%.2f km", spot.distanceMeters / 1000.0)
            }
            holder.tvSpotDistance.text = distText
        } else {
            holder.tvSpotDistance.text = "Menghitung..."
        }

        val menus = spot.menuList
        if (menus.isNotEmpty()) {
            bindMenuRow(holder.rowMenu1, holder.tvMenu1Name, holder.tvMenu1Price, menus.getOrNull(0)?.name, menus.getOrNull(0)?.price)
            bindMenuRow(holder.rowMenu2, holder.tvMenu2Name, holder.tvMenu2Price, menus.getOrNull(1)?.name, menus.getOrNull(1)?.price)
            bindMenuRow(holder.rowMenu3, holder.tvMenu3Name, holder.tvMenu3Price, menus.getOrNull(2)?.name, menus.getOrNull(2)?.price)
        } else {
            bindMenuRow(holder.rowMenu1, holder.tvMenu1Name, holder.tvMenu1Price, "Aneka menu di lokasi", spot.priceRange)
            holder.rowMenu2.visibility = View.GONE
            holder.rowMenu3.visibility = View.GONE
        }

        holder.btnDetail.setOnClickListener { onDetailClick(spot) }
        holder.btnRoute.setOnClickListener { onRouteClick(spot) }
    }

    private fun bindMenuRow(
        row: LinearLayout,
        tvName: TextView,
        tvPrice: TextView,
        name: String?,
        price: String?
    ) {
        if (name != null && price != null) {
            row.visibility = View.VISIBLE
            tvName.text = name
            tvPrice.text = price
        } else {
            row.visibility = View.GONE
        }
    }

    override fun getItemCount() = spots.size
}
