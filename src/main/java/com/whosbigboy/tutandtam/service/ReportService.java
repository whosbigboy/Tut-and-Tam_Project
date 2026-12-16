package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.EventEntity;
import com.whosbigboy.tutandtam.entity.Feedback;
import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.entity.TourJournal;
import com.whosbigboy.tutandtam.exception.BadRequestException;
import com.whosbigboy.tutandtam.exception.NotFoundException;
import com.whosbigboy.tutandtam.repository.EventRepository;
import com.whosbigboy.tutandtam.repository.FeedbackRepository;
import com.whosbigboy.tutandtam.repository.TourJournalRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Отчёты в .xlsx и .docx. Excel остаётся основным форматом и полностью сохранён;
 * Word повторяет структуру: заголовок, подзаголовок, таблица и (для отчёта по туру)
 * необязательный раздел «Анализ тура».
 */
@Service
public class ReportService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.forLanguageTag("ru"));
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.forLanguageTag("ru"));
    private static final String AI_MARKER = "Сформировано автоматически с помощью ИИ.";

    private final TourRepository tourRepository;
    private final TourJournalRepository journalRepository;
    private final EventRepository eventRepository;
    private final FeedbackRepository feedbackRepository;
    private final AiAnalysisService aiAnalysisService;

    public ReportService(TourRepository tourRepository,
                         TourJournalRepository journalRepository,
                         EventRepository eventRepository,
                         FeedbackRepository feedbackRepository,
                         AiAnalysisService aiAnalysisService) {
        this.tourRepository = tourRepository;
        this.journalRepository = journalRepository;
        this.eventRepository = eventRepository;
        this.feedbackRepository = feedbackRepository;
        this.aiAnalysisService = aiAnalysisService;
    }

    /** Совместимый вызов: старый endpoint и старые тесты получают xlsx без ИИ. */
    public byte[] tourReport(String tourId) {
        return tourReport(tourId, "xlsx", false);
    }

    public byte[] tourReport(String tourId, String format, boolean includeAi) {
        Tour tour = tourRepository.findById(tourId).orElseThrow(() -> new NotFoundException("Тур не найден"));
        List<TourJournal> journal = journalRepository.findByTourIdOrderByStartDateAsc(tourId);
        List<TourRow> rows = tourRows(journal);
        String analysis = includeAi ? tourAnalysis(tour, journal, rows) : null;

        if (isDocx(format)) {
            return tourDocx(tour, rows, analysis);
        }
        return tourXlsx(tour, rows, analysis);
    }

    /** Совместимый вызов: xlsx без ИИ. */
    public byte[] periodReport(LocalDate from, LocalDate to, List<String> tourIds) {
        return periodReport(from, to, tourIds, "xlsx", false);
    }

    public byte[] periodReport(LocalDate from, LocalDate to, List<String> tourIds,
                               String format, boolean includeAi) {
        validatePeriod(from, to, tourIds);
        List<Tour> tours = tourIds.stream()
                .distinct()
                .map(id -> tourRepository.findById(id).orElseThrow(() -> new NotFoundException("Тур не найден: " + id)))
                .toList();
        Instant periodStart = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant periodEnd = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        List<PeriodRow> rows = periodRows(tours, periodStart, periodEnd);
        String analysis = includeAi ? periodAnalysis(from, to, tours, periodStart, periodEnd) : null;

        if (isDocx(format)) {
            return periodDocx(from, to, tours, rows, analysis);
        }
        return periodXlsx(from, to, tours, rows, analysis);
    }

    // ---------------- данные ----------------

    private record TourRow(String event, Instant when, String status) {
    }

    private record PeriodRow(String tour, long events, String averageRating) {
    }

    private List<TourRow> tourRows(List<TourJournal> journal) {
        Instant now = Instant.now();
        List<TourRow> rows = new ArrayList<>();
        for (TourJournal item : journal) {
            EventEntity event = eventRepository.findById(item.getEventId()).orElse(null);
            JournalStatus status = JournalStatus.resolve(item, now);
            rows.add(new TourRow(event != null ? event.getName() : item.getEventId(),
                    item.getStartDate(), status.label()));
        }
        return rows;
    }

    private List<PeriodRow> periodRows(List<Tour> tours, Instant periodStart, Instant periodEnd) {
        List<PeriodRow> rows = new ArrayList<>();
        for (Tour tour : tours) {
            long eventsCount = journalRepository.findByTourIdOrderByStartDateAsc(tour.getId()).stream()
                    .filter(item -> isWithinPeriod(item.getStartDate(), periodStart, periodEnd))
                    .count();
            List<Feedback> feedback = feedbackRepository.findByTourIdAndSubmittedAtBetween(
                    tour.getId(), periodStart, periodEnd);
            double avg = feedback.stream().mapToInt(item -> item.getRating() == null ? 0 : item.getRating())
                    .average().orElse(0.0);
            rows.add(new PeriodRow(tour.getName(), eventsCount, String.format(Locale.US, "%.2f", avg)));
        }
        return rows;
    }

    private String tourAnalysis(Tour tour, List<TourJournal> journal, List<TourRow> rows) {
        int done = 0;
        int missed = 0;
        int planned = 0;
        int cancelled = 0;
        List<AiAnalysisService.EventInfo> events = new ArrayList<>();
        Instant now = Instant.now();
        for (int index = 0; index < journal.size(); index++) {
            TourJournal item = journal.get(index);
            JournalStatus status = JournalStatus.resolve(item, now);
            switch (status) {
                case DONE -> done++;
                case MISSED -> missed++;
                case CANCELLED -> cancelled++;
                default -> planned++;
            }
            events.add(new AiAnalysisService.EventInfo(rows.get(index).event(), item.getStartDate(), status.label()));
        }
        List<Feedback> feedback = feedbackRepository.findByTourIdOrderBySubmittedAtDesc(tour.getId());
        double average = feedback.stream().mapToInt(item -> item.getRating() == null ? 0 : item.getRating())
                .average().orElse(0.0);
        List<String> reviews = feedback.stream()
                .map(Feedback::getText)
                .filter(value -> value != null && !value.isBlank())
                .map(AiAnalysisService::anonymize)
                .toList();
        AiAnalysisService.Result result = aiAnalysisService.analyze(new AiAnalysisService.TourAnalysis(
                tour.getName(), tour.getDirection(), tour.getStartDate(), tour.getFinishDate(),
                events, done, missed, planned, cancelled, average, feedback.size(), reviews));
        return result.generatedByAi() ? result.text() + "\n\n" + AI_MARKER : result.text();
    }

    private String periodAnalysis(LocalDate from, LocalDate to, List<Tour> tours,
                                  Instant periodStart, Instant periodEnd) {
        List<AiAnalysisService.EventInfo> events = new ArrayList<>();
        Instant now = Instant.now();
        int done = 0;
        int missed = 0;
        int planned = 0;
        int cancelled = 0;
        List<String> reviews = new ArrayList<>();
        double ratingSum = 0;
        int ratingCount = 0;
        for (Tour tour : tours) {
            for (TourJournal item : journalRepository.findByTourIdOrderByStartDateAsc(tour.getId())) {
                if (!isWithinPeriod(item.getStartDate(), periodStart, periodEnd)) {
                    continue;
                }
                EventEntity event = eventRepository.findById(item.getEventId()).orElse(null);
                JournalStatus status = JournalStatus.resolve(item, now);
                events.add(new AiAnalysisService.EventInfo(event != null ? event.getName() : item.getEventId(),
                        item.getStartDate(), status.label()));
                switch (status) {
                    case DONE -> done++;
                    case MISSED -> missed++;
                    case CANCELLED -> cancelled++;
                    default -> planned++;
                }
            }
            List<Feedback> feedback = feedbackRepository.findByTourIdAndSubmittedAtBetween(
                    tour.getId(), periodStart, periodEnd);
            for (Feedback item : feedback) {
                ratingSum += item.getRating() == null ? 0 : item.getRating();
                ratingCount++;
                if (item.getText() != null && !item.getText().isBlank()) {
                    reviews.add(AiAnalysisService.anonymize(item.getText()));
                }
            }
        }
        AiAnalysisService.Result result = aiAnalysisService.analyze(new AiAnalysisService.TourAnalysis(
                "Период " + from.format(DATE) + " — " + to.format(DATE),
                null, from.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                events, done, missed, planned, cancelled,
                ratingCount == 0 ? 0 : ratingSum / ratingCount, ratingCount, reviews));
        return result.generatedByAi() ? result.text() + "\n\n" + AI_MARKER : result.text();
    }

    private String tourPeriodText(Tour tour) {
        if (tour.getDurationDays() != null && tour.getDurationDays() > 0) {
            return "Длительность: " + tour.getDurationDays() + " дн.";
        }
        return "Даты проведения: " + formatPeriod(tour.getStartDate(), tour.getFinishDate());
    }

    // ---------------- xlsx ----------------

    private byte[] tourXlsx(Tour tour, List<TourRow> rows, String analysis) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Отчёт по туру");
            Styles styles = new Styles(workbook);
            title(sheet, styles, 0, "Тур: " + tour.getName(), 3);
            subtitle(sheet, styles, 1, tourPeriodText(tour)
                    + (tour.getDirection() != null ? " · Направление: " + tour.getDirection() : ""), 3);

            Row header = sheet.createRow(3);
            writeHeader(header, styles, 0, "Мероприятие");
            writeHeader(header, styles, 1, "Дата");
            writeHeader(header, styles, 2, "Статус");

            int rowIndex = 4;
            for (TourRow row : rows) {
                Row sheetRow = sheet.createRow(rowIndex++);
                cell(sheetRow, 0, row.event(), styles.body);
                cell(sheetRow, 1, formatDateTime(row.when()), styles.body);
                cell(sheetRow, 2, row.status(), styles.status(statusColor(row.status())));
            }
            if (rows.isEmpty()) {
                cell(sheet.createRow(rowIndex++), 0, "Мероприятия не запланированы", styles.muted);
            }
            if (analysis != null) {
                rowIndex++;
                title(sheet, styles, rowIndex++, "Анализ тура", 2);
                Row analysisRow = sheet.createRow(rowIndex);
                cell(analysisRow, 0, analysis, styles.analysis);
                sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, 2));
                analysisRow.setHeightInPoints(Math.max(60, analysis.split("\n").length * 15f));
            }
            sheet.setColumnWidth(0, 42 * 256);
            sheet.setColumnWidth(1, 20 * 256);
            sheet.setColumnWidth(2, 16 * 256);
            sheet.createFreezePane(0, 4);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private byte[] periodXlsx(LocalDate from, LocalDate to, List<Tour> tours, List<PeriodRow> rows, String analysis) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Туры за период");
            Styles styles = new Styles(workbook);
            title(sheet, styles, 0, "Туры: " + String.join(", ", tours.stream().map(Tour::getName).toList()), 3);
            subtitle(sheet, styles, 1, "Период: " + from.format(DATE) + " — " + to.format(DATE), 3);

            Row header = sheet.createRow(3);
            writeHeader(header, styles, 0, "Название тура");
            writeHeader(header, styles, 1, "Кол-во мероприятий");
            writeHeader(header, styles, 2, "Оценка тура");

            int rowIndex = 4;
            for (PeriodRow item : rows) {
                Row row = sheet.createRow(rowIndex++);
                cell(row, 0, item.tour(), styles.body);
                cell(row, 1, String.valueOf(item.events()), styles.body);
                cell(row, 2, item.averageRating(), styles.body);
            }
            if (analysis != null) {
                rowIndex++;
                title(sheet, styles, rowIndex++, "Анализ периода", 2);
                Row analysisRow = sheet.createRow(rowIndex);
                cell(analysisRow, 0, analysis, styles.analysis);
                sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, 2));
                analysisRow.setHeightInPoints(Math.max(60, analysis.split("\n").length * 15f));
            }
            sheet.setColumnWidth(0, 40 * 256);
            sheet.setColumnWidth(1, 22 * 256);
            sheet.setColumnWidth(2, 18 * 256);
            sheet.createFreezePane(0, 4);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    // ---------------- docx ----------------

    private byte[] tourDocx(Tour tour, List<TourRow> rows, String analysis) {
        try (XWPFDocument document = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            heading(document, "Отчёт по туру: " + tour.getName());
            paragraph(document, tourPeriodText(tour)
                    + (tour.getDirection() != null ? " · Направление: " + tour.getDirection() : ""));
            XWPFTable table = document.createTable(1, 3);
            setCell(table.getRow(0), 0, "Мероприятие");
            setCell(table.getRow(0), 1, "Дата");
            setCell(table.getRow(0), 2, "Статус");
            for (TourRow row : rows) {
                XWPFTableRow tableRow = table.createRow();
                setCell(tableRow, 0, row.event());
                setCell(tableRow, 1, formatDateTime(row.when()));
                setCell(tableRow, 2, row.status());
            }
            if (analysis != null) {
                heading(document, "Анализ тура");
                paragraph(document, analysis);
            }
            document.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private byte[] periodDocx(LocalDate from, LocalDate to, List<Tour> tours, List<PeriodRow> rows, String analysis) {
        try (XWPFDocument document = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            heading(document, "Туры: " + String.join(", ", tours.stream().map(Tour::getName).toList()));
            paragraph(document, "Период: " + from.format(DATE) + " — " + to.format(DATE));
            XWPFTable table = document.createTable(1, 3);
            setCell(table.getRow(0), 0, "Название тура");
            setCell(table.getRow(0), 1, "Кол-во мероприятий");
            setCell(table.getRow(0), 2, "Оценка тура");
            for (PeriodRow row : rows) {
                XWPFTableRow tableRow = table.createRow();
                setCell(tableRow, 0, row.tour());
                setCell(tableRow, 1, String.valueOf(row.events()));
                setCell(tableRow, 2, row.averageRating());
            }
            if (analysis != null) {
                heading(document, "Анализ периода");
                paragraph(document, analysis);
            }
            document.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void heading(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.LEFT);
        var run = paragraph.createRun();
        run.setBold(true);
        run.setFontSize(14);
        run.setText(text);
    }

    private void paragraph(XWPFDocument document, String text) {
        for (String line : text.split("\\n")) {
            XWPFParagraph paragraph = document.createParagraph();
            paragraph.createRun().setText(line);
        }
    }

    private void setCell(XWPFTableRow row, int index, String value) {
        row.getCell(index).setText(value == null ? "" : value);
    }

    // ---------------- общие ----------------

    private void validatePeriod(LocalDate from, LocalDate to, List<String> tourIds) {
        if (from == null || to == null) {
            throw new BadRequestException("Укажите начало и конец периода");
        }
        if (from.isAfter(to)) {
            throw new BadRequestException("Начало периода не может быть позже конца периода");
        }
        if (tourIds == null || tourIds.isEmpty()) {
            throw new BadRequestException("Выберите хотя бы один тур");
        }
    }

    private boolean isDocx(String format) {
        if (format == null || format.isBlank() || "xlsx".equalsIgnoreCase(format)) {
            return false;
        }
        if ("docx".equalsIgnoreCase(format)) {
            return true;
        }
        throw new BadRequestException("Формат отчёта: xlsx или docx");
    }

    private String statusColor(String status) {
        return switch (status) {
            case "Выполнено", "Пройдено" -> "blue";
            case "Просрочено" -> "red";
            case "Отменено" -> "gray";
            default -> "green";
        };
    }

    private boolean isWithinPeriod(Instant value, Instant from, Instant to) {
        return value != null && !value.isBefore(from) && value.isBefore(to);
    }

    private String formatPeriod(Instant start, Instant finish) {
        ZoneId zone = ZoneId.systemDefault();
        String left = start == null ? "—" : start.atZone(zone).toLocalDate().format(DATE);
        String right = finish == null ? "—" : finish.atZone(zone).toLocalDate().format(DATE);
        return left + " — " + right;
    }

    private String formatDateTime(Instant value) {
        return value == null ? "" : value.atZone(ZoneId.systemDefault()).format(DATE_TIME);
    }

    private void title(Sheet sheet, Styles styles, int rowIndex, String text, int lastColumn) {
        Row row = sheet.createRow(rowIndex);
        cell(row, 0, text, styles.title);
        sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, lastColumn));
    }

    private void subtitle(Sheet sheet, Styles styles, int rowIndex, String text, int lastColumn) {
        Row row = sheet.createRow(rowIndex);
        cell(row, 0, text, styles.subtitle);
        sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, lastColumn));
    }

    private void writeHeader(Row row, Styles styles, int index, String text) {
        cell(row, index, text, styles.header);
    }

    private void cell(Row row, int index, String value, CellStyle style) {
        var cell = row.createCell(index);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private static final class Styles {
        private final CellStyle title;
        private final CellStyle subtitle;
        private final CellStyle header;
        private final CellStyle body;
        private final CellStyle muted;
        private final CellStyle analysis;
        private final CellStyle green;
        private final CellStyle red;
        private final CellStyle blue;
        private final CellStyle gray;

        private Styles(Workbook workbook) {
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            title = workbook.createCellStyle();
            title.setFont(titleFont);

            Font subtitleFont = workbook.createFont();
            subtitleFont.setItalic(true);
            subtitleFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            subtitle = workbook.createCellStyle();
            subtitle.setFont(subtitleFont);

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            header = workbook.createCellStyle();
            header.setFont(headerFont);
            header.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setAlignment(HorizontalAlignment.CENTER);
            border(header);

            body = workbook.createCellStyle();
            border(body);

            muted = workbook.createCellStyle();
            Font mutedFont = workbook.createFont();
            mutedFont.setItalic(true);
            muted.setFont(mutedFont);

            analysis = workbook.createCellStyle();
            analysis.setWrapText(true);
            analysis.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.TOP);

            green = statusStyle(workbook, IndexedColors.LIGHT_GREEN);
            red = statusStyle(workbook, IndexedColors.ROSE);
            blue = statusStyle(workbook, IndexedColors.PALE_BLUE);
            gray = statusStyle(workbook, IndexedColors.GREY_25_PERCENT);
        }

        private static CellStyle statusStyle(Workbook workbook, IndexedColors color) {
            CellStyle style = workbook.createCellStyle();
            style.setFillForegroundColor(color.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            border(style);
            return style;
        }

        private static void border(CellStyle style) {
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
        }

        private CellStyle status(String color) {
            return switch (color) {
                case "blue" -> blue;
                case "red" -> red;
                case "gray" -> gray;
                default -> green;
            };
        }
    }
}
