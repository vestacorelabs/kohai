package org.vestacorelabs.kohai

import com.journeyapps.barcodescanner.CaptureActivity
import com.journeyapps.barcodescanner.DecoratedBarcodeView

/** The QR scanner with a square frame instead of the library's wide one. */
class ScanActivity : CaptureActivity() {
    override fun initializeContent(): DecoratedBarcodeView {
        setContentView(R.layout.scan)
        return findViewById(R.id.zxing_barcode_scanner)
    }
}
