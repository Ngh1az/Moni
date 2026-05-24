package com.example.moni;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class ExportHelper {

    private ExportHelper() {}

    public static void shareCsvMonth(Context context, List<NoteItem> allItems) {
        List<NoteItem> month = ExpensePeriodHelper.currentMonth(allItems);
        StringBuilder sb = new StringBuilder();
        sb.append("Ngay,Loai,Danh muc,Ghi chu,So tien,Don vi\n");
        SimpleDateFormat dayFmt = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        for (NoteItem n : month) {
            long ms = ExpenseDateHelper.parseMillis(n.getCreatedAt());
            String type = TransactionType.isIncome(n.getType()) ? "Thu" : "Chi";
            sb.append(dayFmt.format(new Date(ms))).append(',');
            sb.append(type).append(',');
            sb.append(csv(n.getTitle())).append(',');
            sb.append(csv(n.getContent())).append(',');
            sb.append(n.getAmount() != null ? n.getAmount() : 0).append(',');
            sb.append(CurrencyHelper.normalize(n.getCurrency())).append('\n');
        }
        shareFile(context, sb.toString(), "moni_export.csv", "text/csv");
    }

    public static void sharePdfMonth(Context context, List<NoteItem> allItems) {
        List<NoteItem> month = ExpensePeriodHelper.currentMonth(allItems);
        FinanceSummaryHelper.Summary summary = FinanceSummaryHelper.summarize(context, month);
        Calendar cal = Calendar.getInstance();
        try {
            PdfDocument pdf = new PdfDocument();
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = pdf.startPage(info);
            Canvas canvas = page.getCanvas();
            Paint paint = new Paint();
            paint.setTextSize(14f);
            int y = 40;
            paint.setFakeBoldText(true);
            canvas.drawText("Moni - Bao cao thang " + (cal.get(Calendar.MONTH) + 1) + "/"
                    + cal.get(Calendar.YEAR), 40, y, paint);
            paint.setFakeBoldText(false);
            y += 30;
            canvas.drawText("Thu: " + CurrencyHelper.formatDisplay(context, summary.income), 40, y, paint);
            y += 22;
            canvas.drawText("Chi: " + CurrencyHelper.formatDisplay(context, summary.expense), 40, y, paint);
            y += 22;
            canvas.drawText("So du: " + CurrencyHelper.formatDisplay(context, summary.balance), 40, y, paint);
            y += 30;
            for (NoteItem n : month) {
                if (y > 800) break;
                String sign = TransactionType.isIncome(n.getType()) ? "+" : "-";
                String line = sign + CurrencyHelper.format(context,
                        n.getAmount() != null ? n.getAmount() : 0, n.getCurrency())
                        + " | " + n.getTitle();
                canvas.drawText(line, 40, y, paint);
                y += 18;
            }
            pdf.finishPage(page);
            File dir = new File(context.getCacheDir(), "export");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "moni_report.pdf");
            pdf.writeTo(new FileOutputStream(file));
            pdf.close();
            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.export_share_title)));
        } catch (Exception e) {
            shareTextReport(context, month, summary, cal);
        }
    }

    private static void shareTextReport(Context context, List<NoteItem> month,
                                        FinanceSummaryHelper.Summary summary, Calendar cal) {
        StringBuilder text = new StringBuilder();
        text.append("Moni - Bao cao thang ").append(cal.get(Calendar.MONTH) + 1)
                .append("/").append(cal.get(Calendar.YEAR)).append("\n\n");
        text.append("Thu: ").append(CurrencyHelper.formatDisplay(context, summary.income)).append("\n");
        text.append("Chi: ").append(CurrencyHelper.formatDisplay(context, summary.expense)).append("\n");
        text.append("So du: ").append(CurrencyHelper.formatDisplay(context, summary.balance)).append("\n\n");
        for (NoteItem n : month) {
            String sign = TransactionType.isIncome(n.getType()) ? "+" : "-";
            text.append(sign).append(CurrencyHelper.format(context,
                    n.getAmount() != null ? n.getAmount() : 0, n.getCurrency()));
            text.append(" | ").append(n.getTitle()).append(" | ").append(n.getContent()).append("\n");
        }
        shareFile(context, text.toString(), "moni_report.txt", "text/plain");
    }

    private static String csv(String raw) {
        if (raw == null) return "";
        return raw.replace("\"", "\"\"").replace(",", " ");
    }

    private static void shareFile(Context context, String content, String name, String mime) {
        try {
            File dir = new File(context.getCacheDir(), "export");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, name);
            OutputStreamWriter w = new OutputStreamWriter(
                    new FileOutputStream(file), StandardCharsets.UTF_8);
            w.write(content);
            w.close();
            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(mime);
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.export_share_title)));
        } catch (Exception ignored) {
        }
    }
}
