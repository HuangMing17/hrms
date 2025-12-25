import api from "../axios"
import { LeaveStatus } from "./leave"
import { WorkScheduleStatus } from "./attendance"

export interface AIReportFilters {
  startDate: string
  endDate: string
  departmentId?: number
  departmentName?: string
}

export interface EmployeeAttendanceAggregate {
  employeeId: number
  employeeName: string
  employeeCode?: string
  presentDays: number
  lateDays: number
  absentDays: number
  totalRecords: number
  halfDays?: number
  overtimeHours?: number
}

export interface AttendanceTableRow {
  employeeCode: string
  employeeName: string
  positionTitle: string | null
  totalDays: number
  unpaidLeaveDays: number
  holidayDays: number
  paidLeaveDays: number
  overtimeHours: number
  halfDays: number
}

export interface LeaveStatusSummary {
  status: LeaveStatus
  count: number
  totalDays: number
}

export interface LeaveSummary {
  totalRequests: number
  byStatus: LeaveStatusSummary[]
}

export interface WorkScheduleStatusSummary {
  status: WorkScheduleStatus
  count: number
}

export interface WorkScheduleSummary {
  totalSchedules: number
  totalEmployees: number
  byStatus: WorkScheduleStatusSummary[]
}

export interface AIReportContext {
  filters: AIReportFilters
  generatedAt: string
  reportType?: "overview" | "attendance" | "payroll" | "leave"
  attendance?: {
    totalRecords: number
    totalEmployees: number
    aggregates: EmployeeAttendanceAggregate[]
    detailedMetrics?: any
    workShifts?: any[]
    schedules?: any[]
  }
  attendanceDetails?: any
  payrollSummary?: {
    payPeriodMonth?: number
    payPeriodYear?: number
    totalEmployees?: number
    totalBaseSalary?: number
    totalOvertimePay?: number
    totalAllowances?: number
    totalDeductions?: number
    totalGrossPay?: number
    totalNetPay?: number
  }
  payrollDetails?: {
    preview?: any[]
    departmentReport?: any[]
    detailedMetrics?: any
    allowances?: any[]
  }
  leaveSummary?: LeaveSummary
  leaveDetails?: {
    requests?: any[]
    leaveTypes?: any[]
    detailedMetrics?: any
  }
  attendanceTable?: AttendanceTableRow[]
  // workScheduleSummary?: WorkScheduleSummary
  // scheduleDetails?: {
  //   schedules?: any[]
  //   workShifts?: any[]
  //   detailedMetrics?: any
  // }
}

export const aiReportAPI = {
  async generateReport(context: AIReportContext): Promise<string> {
    const response = await api.post("/api/ai-reports/generate", context)
    // backend có thể trả về { data: { reportText } } hoặc { reportText }
    return (
      response.data?.data?.reportText ||
      response.data?.reportText ||
      response.data?.data ||
      ""
    )
  },

  async generateAttendanceReport(context: AIReportContext): Promise<string> {
    const response = await api.post("/api/ai-reports/generate/attendance", context)
    return (
      response.data?.data?.reportText ||
      response.data?.reportText ||
      response.data?.data ||
      ""
    )
  },

  async generatePayrollReport(context: AIReportContext): Promise<string> {
    const response = await api.post("/api/ai-reports/generate/payroll", context)
    return (
      response.data?.data?.reportText ||
      response.data?.reportText ||
      response.data?.data ||
      ""
    )
  },

  async generateLeaveReport(context: AIReportContext): Promise<string> {
    const response = await api.post("/api/ai-reports/generate/leave", context)
    return (
      response.data?.data?.reportText ||
      response.data?.reportText ||
      response.data?.data ||
      ""
    )
  },

  async generateScheduleReport(context: AIReportContext): Promise<string> {
    const response = await api.post("/api/ai-reports/generate/schedule", context)
    return (
      response.data?.data?.reportText ||
      response.data?.reportText ||
      response.data?.data ||
      ""
    )
  },

  async sendReportEmail(payload: {
    reportText: string
    filters: AIReportFilters
    recipientEmail: string
  }): Promise<void> {
    await api.post("/api/ai-reports/send-email", payload)
  },

  async exportReportDocx(payload: {
    reportText: string
    filters: AIReportFilters
  }): Promise<Blob> {
    const response = await api.post("/api/ai-reports/export-docx", payload, {
      responseType: "blob",
    })
    return response.data
  },
}