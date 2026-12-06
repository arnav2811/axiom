import in.carbon.core.Activity;
import in.carbon.core.AuditExport;
import in.carbon.core.Category;
import in.carbon.core.Factor;
import in.carbon.core.FactorStatus;
import in.carbon.core.LocalStore;
import in.carbon.core.Scope;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Generates fictional browser fixtures through the actual desktop export API. */
class CompanionAuditFixtures {
    public static void main(String[] args) throws Exception {
        Path output = Path.of(args[1]);
        Files.createDirectories(output);
        List<Activity> demo = new LocalStore(Path.of(args[0])).load();
        YearMonth march = YearMonth.of(2027, 3);
        String house = AuditExport.prepare(demo, march, Scope.HOUSEHOLD).csv();
        Files.writeString(output.resolve("march-household.csv"), house);

        Factor factor = new Factor(new BigDecimal("0.625"), "kWh", "CO2E",
                "Fictional café, \"meter\"\n<i>literal label</i>", "2027", "Fictional region",
                "Purchased electricity", FactorStatus.USER_SUPPLIED);
        LocalDate day = LocalDate.of(2027, 4, 9);
        Activity personal = new Activity("browser-qa", Category.ELECTRICITY, new BigDecimal("10"),
                Scope.PERSONAL, false, factor, "Private fictional note", day, new BigDecimal("8"));
        String individual = AuditExport.prepare(List.of(personal), YearMonth.from(day), Scope.PERSONAL).csv();
        Files.writeString(output.resolve("april-personal.csv"), individual);
        LocalDate marchDay = day.minusMonths(1);
        Activity personalInMarch = new Activity("browser-qa-march", personal.category(), personal.quantity(),
                personal.scope(), false, factor, personal.note(), marchDay, personal.tariffInrPerKwh());
        String otherScope = AuditExport.prepare(List.of(personalInMarch), march, Scope.PERSONAL).csv();
        String otherMonth = AuditExport.prepare(demo, march.minusMonths(1), Scope.HOUSEHOLD).csv();
        Files.writeString(output.resolve("mixed-scope.csv"), house + dataRows(otherScope));
        Files.writeString(output.resolve("mixed-month.csv"), house + dataRows(otherMonth));
        Files.writeString(output.resolve("empty.csv"), AuditExport.prepare(List.of(), march, Scope.HOUSEHOLD).csv());
    }

    private static String dataRows(String auditCsv) {
        return auditCsv.substring(auditCsv.indexOf('\n') + 1);
    }
}
