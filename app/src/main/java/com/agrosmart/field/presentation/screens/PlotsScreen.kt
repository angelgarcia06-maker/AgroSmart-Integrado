package com.agrosmart.field.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.theme.CreamBackground
import com.agrosmart.field.ui.theme.DarkText
import com.agrosmart.field.ui.theme.MutedText

@Composable
fun PlotsScreen(
    viewModel: AgroSmartViewModel,
    onNavigateToPlotDetail: (String) -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsState()
    val visiblePlots by viewModel.visiblePlots.collectAsState()
    val pendingAlerts by viewModel.pendingAlerts.collectAsState()
    val allReadings by viewModel.allReadings.collectAsState()

    // Sort plots needing attention first
    val sortedPlots = visiblePlots.sortedByDescending { plot ->
        pendingAlerts.any { it.plotId == plot.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gestión de Parcelas",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )
                DemoBadge()
            }

            Text(
                text = if (activeUser?.role == "TECHNICIAN") {
                    "Vista de Técnico: 5 parcelas piloto en Tambogrande, Valle San Lorenzo"
                } else {
                    "Vista de Productor: Parcelas asignadas a ${activeUser?.name}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MutedText,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
        }

        items(sortedPlots, key = { it.id }) { plot ->
            val latestReading = allReadings.filter { it.plotId == plot.id }.maxByOrNull { it.timestampEpochMs }
            val hasAlert = pendingAlerts.any { it.plotId == plot.id }
            PlotCardItem(
                plot = plot,
                hasAlert = hasAlert,
                latestReading = latestReading,
                onClick = { onNavigateToPlotDetail(plot.id) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            AgronomicDisclaimerCard()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
