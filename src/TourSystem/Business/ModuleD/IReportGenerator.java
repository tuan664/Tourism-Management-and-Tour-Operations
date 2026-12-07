package TourSystem.Business.ModuleD;

import TourSystem.Domain.ModuleD.Report;
import TourSystem.Domain.ModuleD.ReportCriteria;

public interface IReportGenerator {
    Report generate(ReportCriteria criteria);
}
