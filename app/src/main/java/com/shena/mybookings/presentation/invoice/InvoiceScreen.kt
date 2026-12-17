package com.shena.mybookings.presentation.invoice

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.domain.invoice.InvoiceRenderer
import com.shena.mybookings.presentation.components.LoadingBox
import com.shena.mybookings.presentation.components.PrimaryButton
import com.shena.mybookings.presentation.components.SecondaryButton
import com.shena.mybookings.util.FileShare
import com.shena.mybookings.util.formatMoney

@Composable
fun InvoiceScreen(vm: InvoiceViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (s.loading) { LoadingBox(); return }
    val invoice = s.invoice
    if (invoice == null) {
        Box(Modifier.fillMaxSize()) {
            Text(s.error ?: "Unable to build invoice", Modifier.padding(24.dp))
        }
        return
    }

    val balanceDue = formatMoney(invoice.financialSnapshot.remainingBalance, invoice.businessSnapshot.currency)
    // Share messages show the balance due only, never the invoice number (it's on the file itself).
    val balanceText = "Balance due $balanceDue"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        s.preview?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Invoice preview",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
            )
        }
        Spacer(Modifier.height(20.dp))

        PrimaryButton("Share PDF via WhatsApp", icon = Icons.Default.Share, modifier = Modifier.fillMaxWidth(),
            onClick = {
                val pdf = InvoiceRenderer.writePdf(context, invoice)
                FileShare.shareToWhatsApp(context, pdf, "application/pdf", balanceText)
            })
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Share PDF", icon = Icons.Default.PictureAsPdf, modifier = Modifier.weight(1f),
                onClick = {
                    val pdf = InvoiceRenderer.writePdf(context, invoice)
                    FileShare.share(context, pdf, "application/pdf", balanceText)
                })
            SecondaryButton("Share Image", icon = Icons.Default.Image, modifier = Modifier.weight(1f),
                onClick = {
                    val png = InvoiceRenderer.writePng(context, invoice)
                    FileShare.share(context, png, "image/png", balanceText)
                })
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Download PDF", icon = Icons.Default.Download, modifier = Modifier.weight(1f),
                onClick = {
                    val pdf = InvoiceRenderer.writePdf(context, invoice)
                    val ok = FileShare.saveToDownloads(context, pdf, "application/pdf")
                    toast(context, if (ok) "Saved to Downloads" else "Couldn't save PDF")
                })
            SecondaryButton("Print", icon = Icons.Default.Print, modifier = Modifier.weight(1f),
                onClick = {
                    val pdf = InvoiceRenderer.writePdf(context, invoice)
                    FileShare.print(context, pdf, "Invoice ${invoice.invoiceNumber}")
                })
        }
        Spacer(Modifier.height(10.dp))
        SecondaryButton("Save Image to device", icon = Icons.Default.Download, modifier = Modifier.fillMaxWidth(),
            onClick = {
                val png = InvoiceRenderer.writePng(context, invoice)
                val ok = FileShare.saveToDownloads(context, png, "image/png")
                toast(context, if (ok) "Image saved to Downloads" else "Couldn't save image")
            })
        Spacer(Modifier.height(28.dp))
    }
}

private fun toast(context: android.content.Context, msg: String) =
    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
