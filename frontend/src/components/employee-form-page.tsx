"use client"

import { useState, useEffect } from "react"
import { ArrowLeft, Save, X } from "lucide-react"
import { Card, CardContent, CardHeader, CardTitle } from "./ui/card"
import { Button } from "./ui/button"
import { Input } from "./ui/input"
import { Label } from "./ui/label"
import { Textarea } from "./ui/textarea"
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "./ui/select"
import { Separator } from "./ui/separator"
import { Alert, AlertDescription } from "./ui/alert"
import { employeeAPI, Employee, EmployeeStatus, Gender, MaritalStatus, CreateEmployeeRequest, UpdateEmployeeRequest } from "../lib/api/employee"
import { departmentAPI, Department } from "../lib/api/department"
import { positionAPI, Position } from "../lib/api/position"
import { attendanceAPI } from "../lib/api/attendance"

// Status options
const STATUS_OPTIONS: { value: EmployeeStatus; label: string }[] = [
    { value: EmployeeStatus.ACTIVE, label: 'Đang làm việc' },
    { value: EmployeeStatus.INACTIVE, label: 'Tạm dừng' },
    { value: EmployeeStatus.TERMINATED, label: 'Đã nghỉ việc' },
    { value: EmployeeStatus.ON_LEAVE, label: 'Nghỉ phép' },
    { value: EmployeeStatus.PROBATION, label: 'Thử việc' }
]

// Gender options
const GENDER_OPTIONS: { value: Gender; label: string }[] = [
    { value: Gender.MALE, label: 'Nam' },
    { value: Gender.FEMALE, label: 'Nữ' },
    { value: Gender.OTHER, label: 'Khác' }
]

// Marital status options
const MARITAL_STATUS_OPTIONS: { value: MaritalStatus; label: string }[] = [
    { value: MaritalStatus.SINGLE, label: 'Độc thân' },
    { value: MaritalStatus.MARRIED, label: 'Đã kết hôn' },
    { value: MaritalStatus.DIVORCED, label: 'Ly dị' },
    { value: MaritalStatus.WIDOWED, label: 'Góa' },
    { value: MaritalStatus.SEPARATED, label: 'Ly thân' }
]

// Form data type
interface EmployeeFormData {
    firstName: string
    lastName: string
    email: string
    phone: string
    address: string
    birthDate: string
    nationalId: string
    gender: Gender
    maritalStatus: MaritalStatus
    hireDate: string
    terminationDate?: string
    status: EmployeeStatus
    emergencyContact: string
    emergencyPhone: string
    departmentId?: number
    positionId?: number
    managerId?: number
    workShiftId?: number
    educationLevel?: string
    educationMajor?: string
    educationSchool?: string
    educationGraduationYear?: number
    yearsOfExperience?: number
    previousExperience?: string
    skills?: string
    languages?: string
    certifications?: string
    bio?: string
    linkedinUrl?: string
    portfolioUrl?: string
}

interface EmployeeFormPageProps {
    mode: 'create' | 'edit'
    employeeId?: number
    onBack: () => void
    onSuccess: () => void
}

export function EmployeeFormPage({ mode, employeeId, onBack, onSuccess }: EmployeeFormPageProps) {
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const [formData, setFormData] = useState<EmployeeFormData>({
        firstName: "",
        lastName: "",
        email: "",
        phone: "",
        address: "",
        birthDate: "",
        nationalId: "",
        gender: Gender.MALE,
        maritalStatus: MaritalStatus.SINGLE,
        hireDate: new Date().toISOString().split('T')[0],
        status: EmployeeStatus.ACTIVE,
        emergencyContact: "",
        emergencyPhone: "",
        departmentId: undefined,
        positionId: undefined,
        managerId: undefined,
        workShiftId: undefined
    })

    // Data for dropdowns
    const [departments, setDepartments] = useState<Department[]>([])
    const [positions, setPositions] = useState<Position[]>([])
    const [filteredPositions, setFilteredPositions] = useState<Position[]>([])
    const [workShifts, setWorkShifts] = useState<any[]>([])
    const [employees, setEmployees] = useState<Employee[]>([])

    // Load initial data
    useEffect(() => {
        loadDepartments()
        loadWorkShifts()
        loadPositions()
        if (mode === 'edit' && employeeId) {
            loadEmployee(employeeId)
        }
        loadEmployees()
    }, [mode, employeeId])

    // Load filtered positions when departmentId changes
    useEffect(() => {
        if (formData.departmentId) {
            loadPositionsByDepartment(formData.departmentId)
        } else {
            setFilteredPositions([])
        }
    }, [formData.departmentId])

    const loadDepartments = async () => {
        try {
            const data = await departmentAPI.getDepartments()
            setDepartments(data)
        } catch (err: any) {
            console.error('Error loading departments:', err)
        }
    }

    const loadPositions = async () => {
        try {
            const data = await positionAPI.getPositions()
            setPositions(data)
        } catch (err: any) {
            console.error('Error loading positions:', err)
        }
    }

    const loadPositionsByDepartment = async (departmentId: number) => {
        try {
            const data = await positionAPI.getPositionsByDepartment(departmentId)
            setFilteredPositions(data)
            if (formData.positionId) {
                const currentPosition = data.find(p => p.id === formData.positionId)
                if (!currentPosition) {
                    setFormData(prev => ({ ...prev, positionId: undefined }))
                }
            }
        } catch (err: any) {
            console.error('Error loading positions by department:', err)
            const filtered = positions.filter(p => p.departmentId === departmentId)
            setFilteredPositions(filtered)
        }
    }

    const loadWorkShifts = async () => {
        try {
            const data = await attendanceAPI.getWorkShifts()
            setWorkShifts(data)
        } catch (err: any) {
            console.error('Error loading work shifts:', err)
        }
    }

    const loadEmployees = async () => {
        try {
            const result = await employeeAPI.getAllEmployees(0, 1000)
            setEmployees(result.employees)
        } catch (err: any) {
            console.error('Error loading employees:', err)
        }
    }

    const loadEmployee = async (id: number) => {
        setLoading(true)
        try {
            const employee = await employeeAPI.getEmployeeById(id)
            setFormData({
                firstName: employee.firstName,
                lastName: employee.lastName,
                email: employee.email,
                phone: employee.phone || "",
                address: employee.address || "",
                birthDate: employee.birthDate || "",
                nationalId: employee.nationalId || "",
                gender: employee.gender || Gender.MALE,
                maritalStatus: employee.maritalStatus || MaritalStatus.SINGLE,
                hireDate: employee.hireDate,
                terminationDate: employee.terminationDate || "",
                status: employee.status,
                emergencyContact: employee.emergencyContact || "",
                emergencyPhone: employee.emergencyPhone || "",
                departmentId: employee.departmentId,
                positionId: employee.positionId,
                managerId: employee.managerId,
                workShiftId: employee.workShiftId,
                educationLevel: employee.educationLevel,
                educationMajor: employee.educationMajor,
                educationSchool: employee.educationSchool,
                educationGraduationYear: employee.educationGraduationYear,
                yearsOfExperience: employee.yearsOfExperience,
                previousExperience: employee.previousExperience,
                skills: employee.skills,
                languages: employee.languages,
                certifications: employee.certifications,
                bio: employee.bio,
                linkedinUrl: employee.linkedinUrl,
                portfolioUrl: employee.portfolioUrl
            })
            if (employee.departmentId) {
                await loadPositionsByDepartment(employee.departmentId)
            }
        } catch (err: any) {
            setError(err.message || "Không thể tải thông tin nhân viên")
        } finally {
            setLoading(false)
        }
    }

    const sanitizeOptionalString = (value?: string | null) => {
        if (value === undefined || value === null) return undefined
        const trimmed = value.trim()
        return trimmed.length > 0 ? trimmed : undefined
    }

    const convertToJSONArray = (value?: string | null): string | undefined => {
        if (!value || !value.trim()) return undefined
        const items = value.split(';')
            .map(item => item.trim())
            .filter(item => item.length > 0)
        if (items.length === 0) return undefined
        return JSON.stringify(items)
    }

    const convertLanguagesToJSON = (value?: string | null): string | undefined => {
        if (!value || !value.trim()) return undefined
        const items = value.split(';')
            .map(item => item.trim())
            .filter(item => item.length > 0)
            .map(item => {
                const parts = item.split(':').map(p => p.trim())
                if (parts.length >= 2) {
                    return { language: parts[0], level: parts[1] }
                } else {
                    return { language: parts[0], level: "Basic" }
                }
            })
        if (items.length === 0) return undefined
        return JSON.stringify(items)
    }

    const convertJSONArrayToDisplay = (jsonString?: string | null): string => {
        if (!jsonString || !jsonString.trim()) return ""
        try {
            const arr = JSON.parse(jsonString)
            if (Array.isArray(arr)) {
                return arr.join('; ')
            }
        } catch {
            return jsonString
        }
        return ""
    }

    const convertLanguagesToDisplay = (jsonString?: string | null): string => {
        if (!jsonString || !jsonString.trim()) return ""
        try {
            const arr = JSON.parse(jsonString)
            if (Array.isArray(arr)) {
                return arr.map((item: any) => {
                    if (typeof item === 'object' && item.language) {
                        return `${item.language}: ${item.level || 'Basic'}`
                    } else {
                        return String(item)
                    }
                }).join('; ')
            }
        } catch {
            return jsonString
        }
        return ""
    }

    const handleSubmit = async () => {
        if (!formData.firstName.trim() || !formData.lastName.trim() || !formData.email.trim()) {
            setError("Vui lòng nhập đầy đủ thông tin bắt buộc")
            return
        }

        if (mode === 'create' && !formData.departmentId) {
            setError("Vui lòng chọn phòng ban trước khi tạo nhân viên")
            return
        }

        setLoading(true)
        setError(null)

        try {
            if (mode === 'create') {
                const payload: CreateEmployeeRequest = {
                    firstName: formData.firstName.trim(),
                    lastName: formData.lastName.trim(),
                    email: formData.email.trim(),
                    phone: sanitizeOptionalString(formData.phone),
                    address: sanitizeOptionalString(formData.address),
                    birthDate: sanitizeOptionalString(formData.birthDate),
                    nationalId: sanitizeOptionalString(formData.nationalId),
                    gender: formData.gender,
                    maritalStatus: formData.maritalStatus,
                    hireDate: formData.hireDate,
                    status: formData.status,
                    emergencyContact: sanitizeOptionalString(formData.emergencyContact),
                    emergencyPhone: sanitizeOptionalString(formData.emergencyPhone),
                    departmentId: formData.departmentId,
                    positionId: formData.positionId,
                    managerId: formData.managerId,
                    workShiftId: formData.workShiftId,
                    educationLevel: formData.educationLevel,
                    educationMajor: formData.educationMajor,
                    educationSchool: formData.educationSchool,
                    educationGraduationYear: formData.educationGraduationYear,
                    yearsOfExperience: formData.yearsOfExperience,
                    previousExperience: formData.previousExperience,
                    skills: formData.skills,
                    languages: formData.languages,
                    certifications: formData.certifications,
                    bio: formData.bio,
                    linkedinUrl: formData.linkedinUrl,
                    portfolioUrl: formData.portfolioUrl
                }
                await employeeAPI.createEmployee(payload)
            } else if (mode === 'edit' && employeeId) {
                const updateData: UpdateEmployeeRequest = {
                    firstName: formData.firstName.trim(),
                    lastName: formData.lastName.trim(),
                    email: formData.email.trim(),
                    phone: sanitizeOptionalString(formData.phone),
                    address: sanitizeOptionalString(formData.address),
                    birthDate: sanitizeOptionalString(formData.birthDate),
                    nationalId: sanitizeOptionalString(formData.nationalId),
                    gender: formData.gender,
                    maritalStatus: formData.maritalStatus,
                    hireDate: formData.hireDate,
                    terminationDate: sanitizeOptionalString(formData.terminationDate),
                    status: formData.status,
                    emergencyContact: sanitizeOptionalString(formData.emergencyContact),
                    emergencyPhone: sanitizeOptionalString(formData.emergencyPhone),
                    departmentId: formData.departmentId,
                    positionId: formData.positionId,
                    managerId: formData.managerId !== undefined ? formData.managerId : null,
                    workShiftId: formData.workShiftId !== undefined ? formData.workShiftId : null,
                    educationLevel: formData.educationLevel,
                    educationMajor: formData.educationMajor,
                    educationSchool: formData.educationSchool,
                    educationGraduationYear: formData.educationGraduationYear,
                    yearsOfExperience: formData.yearsOfExperience,
                    previousExperience: formData.previousExperience,
                    skills: formData.skills,
                    languages: formData.languages,
                    certifications: formData.certifications,
                    bio: formData.bio,
                    linkedinUrl: formData.linkedinUrl,
                    portfolioUrl: formData.portfolioUrl
                }
                await employeeAPI.updateEmployee(employeeId, updateData)
            }
            
            // Quay lại trang manage sau khi thành công
            onSuccess()
        } catch (err: any) {
            setError(err.message || `Không thể ${mode === 'create' ? 'tạo' : 'cập nhật'} nhân viên`)
        } finally {
            setLoading(false)
        }
    }

    if (loading && mode === 'edit') {
        return (
            <div className="flex items-center justify-center min-h-[400px]">
                <div className="w-6 h-6 border-2 border-purple-500 border-t-transparent rounded-full animate-spin"></div>
            </div>
        )
    }

    return (
        <div className="h-full flex flex-col max-w-[95vw] mx-auto">
            {/* Header - Compact */}
            <div className="flex items-center justify-between mb-3 flex-shrink-0">
                <div className="flex items-center gap-3">
                    <Button variant="ghost" size="icon" onClick={onBack} className="h-8 w-8">
                        <ArrowLeft className="h-4 w-4" />
                    </Button>
                    <h1 className="text-2xl font-bold bg-gradient-to-r from-pink-500 to-purple-600 bg-clip-text text-transparent">
                        {mode === 'create' ? 'Thêm Nhân Viên Mới' : 'Chỉnh Sửa Nhân Viên'}
                    </h1>
                </div>
                <div className="flex gap-3">
                    <Button variant="outline" onClick={onBack} disabled={loading} className="h-9">
                        <X className="h-4 w-4 mr-2" />
                        Hủy
                    </Button>
                    <Button 
                        onClick={handleSubmit} 
                        disabled={loading}
                        className="bg-gradient-to-r from-pink-500 to-purple-600 hover:from-pink-600 hover:to-purple-700 text-white h-9"
                    >
                        <Save className="h-4 w-4 mr-2" />
                        {loading ? (mode === 'create' ? 'Đang tạo...' : 'Đang cập nhật...') : (mode === 'create' ? 'Tạo nhân viên' : 'Cập nhật')}
                    </Button>
                </div>
            </div>

            {/* Error Alert - Compact */}
            {error && (
                <Alert variant="destructive" className="mb-3 flex-shrink-0">
                    <AlertDescription className="text-sm">{error}</AlertDescription>
                </Alert>
            )}

            {/* Form Sections - Scrollable */}
            <div className="flex-1 overflow-y-auto pr-2">
                <div className="grid grid-cols-2 gap-3">
                    {/* Thông tin cơ bản */}
                    <Card className="shadow-vibrant hover-glow border-gradient">
                        <CardHeader className="pb-3">
                            <CardTitle className="text-base">Thông tin cơ bản</CardTitle>
                        </CardHeader>
                        <CardContent className="space-y-2">
                            <div className="grid grid-cols-2 gap-2">
                                <div>
                                    <Label htmlFor="firstName" className="text-xs">Tên *</Label>
                                    <Input
                                        id="firstName"
                                        value={formData.firstName}
                                        onChange={(e) => setFormData(prev => ({ ...prev, firstName: e.target.value }))}
                                        placeholder="Nhập tên"
                                        className="h-8 text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="lastName" className="text-xs">Họ *</Label>
                                    <Input
                                        id="lastName"
                                        value={formData.lastName}
                                        onChange={(e) => setFormData(prev => ({ ...prev, lastName: e.target.value }))}
                                        placeholder="Nhập họ"
                                        className="h-8 text-sm"
                                    />
                                </div>
                            </div>
                            <div>
                                <Label htmlFor="email" className="text-xs">Email *</Label>
                                <Input
                                    id="email"
                                    type="email"
                                    value={formData.email}
                                    onChange={(e) => setFormData(prev => ({ ...prev, email: e.target.value }))}
                                    placeholder="Nhập email"
                                    className="h-8 text-sm"
                                />
                            </div>
                            <div className="grid grid-cols-2 gap-2">
                                <div>
                                    <Label htmlFor="phone" className="text-xs">Số điện thoại</Label>
                                    <Input
                                        id="phone"
                                        value={formData.phone}
                                        onChange={(e) => setFormData(prev => ({ ...prev, phone: e.target.value }))}
                                        placeholder="Số điện thoại"
                                        className="h-8 text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="birthDate" className="text-xs">Ngày sinh</Label>
                                    <Input
                                        id="birthDate"
                                        type="date"
                                        value={formData.birthDate}
                                        onChange={(e) => setFormData(prev => ({ ...prev, birthDate: e.target.value }))}
                                        className="h-8 text-sm"
                                    />
                                </div>
                            </div>
                            <div className="grid grid-cols-2 gap-2">
                                <div>
                                    <Label htmlFor="nationalId" className="text-xs">CMND/CCCD</Label>
                                    <Input
                                        id="nationalId"
                                        value={formData.nationalId}
                                        onChange={(e) => setFormData(prev => ({ ...prev, nationalId: e.target.value }))}
                                        placeholder="CMND/CCCD"
                                        className="h-8 text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="gender" className="text-xs">Giới tính</Label>
                                    <Select
                                        value={formData.gender}
                                        onValueChange={(value) => setFormData(prev => ({ ...prev, gender: value as Gender }))}
                                    >
                                        <SelectTrigger className="h-8 text-sm">
                                            <SelectValue />
                                        </SelectTrigger>
                                        <SelectContent>
                                            {GENDER_OPTIONS.map((option) => (
                                                <SelectItem key={option.value} value={option.value}>
                                                    {option.label}
                                                </SelectItem>
                                            ))}
                                        </SelectContent>
                                    </Select>
                                </div>
                            </div>
                            <div className="grid grid-cols-2 gap-2">
                                <div>
                                    <Label htmlFor="maritalStatus" className="text-xs">Tình trạng hôn nhân</Label>
                                    <Select
                                        value={formData.maritalStatus}
                                        onValueChange={(value) => setFormData(prev => ({ ...prev, maritalStatus: value as MaritalStatus }))}
                                    >
                                        <SelectTrigger className="h-8 text-sm">
                                            <SelectValue />
                                        </SelectTrigger>
                                        <SelectContent>
                                            {MARITAL_STATUS_OPTIONS.map((option) => (
                                                <SelectItem key={option.value} value={option.value}>
                                                    {option.label}
                                                </SelectItem>
                                            ))}
                                        </SelectContent>
                                    </Select>
                                </div>
                                <div>
                                    <Label htmlFor="status" className="text-xs">Trạng thái</Label>
                                    <Select
                                        value={formData.status}
                                        onValueChange={(value) => setFormData(prev => ({ ...prev, status: value as EmployeeStatus }))}
                                    >
                                        <SelectTrigger className="h-8 text-sm">
                                            <SelectValue />
                                        </SelectTrigger>
                                        <SelectContent>
                                            {STATUS_OPTIONS.map((option) => (
                                                <SelectItem key={option.value} value={option.value}>
                                                    {option.label}
                                                </SelectItem>
                                            ))}
                                        </SelectContent>
                                    </Select>
                                </div>
                            </div>
                            <div>
                                <Label htmlFor="address" className="text-xs">Địa chỉ</Label>
                                <Textarea
                                    id="address"
                                    value={formData.address}
                                    onChange={(e) => setFormData(prev => ({ ...prev, address: e.target.value }))}
                                    placeholder="Nhập địa chỉ"
                                    rows={2}
                                    className="text-sm"
                                />
                            </div>
                        </CardContent>
                    </Card>

                    {/* Thông tin công việc & Liên hệ khẩn cấp */}
                    <Card className="shadow-vibrant hover-glow border-gradient">
                        <CardHeader className="pb-3">
                            <CardTitle className="text-base">Thông tin công việc & Liên hệ khẩn cấp</CardTitle>
                        </CardHeader>
                        <CardContent className="space-y-2">
                            <div className="grid grid-cols-2 gap-2">
                                <div>
                                    <Label htmlFor="hireDate" className="text-xs">Ngày vào làm *</Label>
                                    <Input
                                        id="hireDate"
                                        type="date"
                                        value={formData.hireDate}
                                        onChange={(e) => setFormData(prev => ({ ...prev, hireDate: e.target.value }))}
                                        className="h-8 text-sm"
                                    />
                                </div>
                                {mode === 'edit' && (
                                    <div>
                                        <Label htmlFor="terminationDate" className="text-xs">Ngày nghỉ việc</Label>
                                        <Input
                                            id="terminationDate"
                                            type="date"
                                            value={formData.terminationDate || ""}
                                            onChange={(e) => setFormData(prev => ({ ...prev, terminationDate: e.target.value }))}
                                            className="h-8 text-sm"
                                        />
                                    </div>
                                )}
                            </div>
                            <div className="grid grid-cols-2 gap-2">
                                <div>
                                    <Label htmlFor="departmentId" className="text-xs">Phòng ban *</Label>
                                    <Select
                                        value={formData.departmentId?.toString() || ""}
                                        onValueChange={(value) => {
                                            const deptId = value ? parseInt(value) : undefined
                                            setFormData(prev => ({ 
                                                ...prev, 
                                                departmentId: deptId,
                                                positionId: undefined
                                            }))
                                        }}
                                    >
                                        <SelectTrigger className="h-8 text-sm">
                                            <SelectValue placeholder="Chọn phòng ban" />
                                        </SelectTrigger>
                                        <SelectContent>
                                            {departments.map((dept) => (
                                                <SelectItem key={dept.id} value={dept.id.toString()}>
                                                    {dept.name}
                                                </SelectItem>
                                            ))}
                                        </SelectContent>
                                    </Select>
                                </div>
                                <div>
                                    <Label htmlFor="positionId" className="text-xs">Chức vụ</Label>
                                    <Select
                                        value={formData.positionId?.toString() || ""}
                                        onValueChange={(value) => setFormData(prev => ({ ...prev, positionId: value ? parseInt(value) : undefined }))}
                                        disabled={!formData.departmentId}
                                    >
                                        <SelectTrigger className={`h-8 text-sm ${!formData.departmentId ? "opacity-50 cursor-not-allowed" : ""}`}>
                                            <SelectValue placeholder={formData.departmentId ? "Chọn chức vụ" : "Chọn phòng ban trước"} />
                                        </SelectTrigger>
                                        <SelectContent>
                                            {filteredPositions.length > 0 ? (
                                                filteredPositions.map((pos) => (
                                                    <SelectItem key={pos.id} value={pos.id.toString()}>
                                                        {pos.title}
                                                    </SelectItem>
                                                ))
                                            ) : (
                                                <div className="px-2 py-1.5 text-sm text-muted-foreground">
                                                    {formData.departmentId ? "Không có chức vụ nào" : "Chọn phòng ban trước"}
                                                </div>
                                            )}
                                        </SelectContent>
                                    </Select>
                                </div>
                            </div>
                            <div className="grid grid-cols-2 gap-2">
                                <div>
                                    <Label htmlFor="managerId" className="text-xs">Quản lý trực tiếp</Label>
                                    <Select
                                        value={formData.managerId?.toString() || "none"}
                                        onValueChange={(value) => {
                                            if (value === "none") {
                                                setFormData(prev => ({ ...prev, managerId: undefined }))
                                            } else {
                                                const managerId = parseInt(value)
                                                if (!isNaN(managerId)) {
                                                    setFormData(prev => ({ ...prev, managerId: managerId }))
                                                }
                                            }
                                        }}
                                    >
                                        <SelectTrigger className="h-8 text-sm">
                                            <SelectValue placeholder="Chọn quản lý" />
                                        </SelectTrigger>
                                        <SelectContent className="max-h-[200px] overflow-y-auto">
                                            <SelectItem value="none">Không có</SelectItem>
                                            {employees
                                                .filter(emp => mode === 'create' || emp.id !== employeeId)
                                                .map((emp) => (
                                                    <SelectItem key={emp.id} value={emp.id.toString()}>
                                                        {emp.fullName} ({emp.employeeCode})
                                                    </SelectItem>
                                                ))}
                                        </SelectContent>
                                    </Select>
                                </div>
                                <div>
                                    <Label htmlFor="workShiftId" className="text-xs">Ca làm việc</Label>
                                    <Select
                                        value={formData.workShiftId?.toString() || "none"}
                                        onValueChange={(value) => setFormData(prev => ({ ...prev, workShiftId: value === "none" ? undefined : parseInt(value) }))}
                                    >
                                        <SelectTrigger className="h-8 text-sm">
                                            <SelectValue placeholder="Chọn ca làm việc" />
                                        </SelectTrigger>
                                        <SelectContent>
                                            <SelectItem value="none">Không có</SelectItem>
                                            {workShifts.map((shift) => (
                                                <SelectItem key={shift.id} value={shift.id.toString()}>
                                                    {shift.name} ({shift.startTime} - {shift.endTime})
                                                </SelectItem>
                                            ))}
                                        </SelectContent>
                                    </Select>
                                </div>
                            </div>
                            <div className="grid grid-cols-2 gap-2">
                                <div>
                                    <Label htmlFor="emergencyContact" className="text-xs">Tên người liên hệ khẩn cấp</Label>
                                    <Input
                                        id="emergencyContact"
                                        value={formData.emergencyContact}
                                        onChange={(e) => setFormData(prev => ({ ...prev, emergencyContact: e.target.value }))}
                                        placeholder="Tên người liên hệ"
                                        className="h-8 text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="emergencyPhone" className="text-xs">Số điện thoại khẩn cấp</Label>
                                    <Input
                                        id="emergencyPhone"
                                        value={formData.emergencyPhone}
                                        onChange={(e) => setFormData(prev => ({ ...prev, emergencyPhone: e.target.value }))}
                                        placeholder="Số điện thoại"
                                        className="h-8 text-sm"
                                    />
                                </div>
                            </div>
                        </CardContent>
                    </Card>

                    {/* Thông tin CV/Resume */}
                    <Card className="shadow-vibrant hover-glow border-gradient col-span-2">
                        <CardHeader className="pb-3">
                            <CardTitle className="text-base">Thông tin CV/Resume (Tùy chọn)</CardTitle>
                        </CardHeader>
                        <CardContent className="space-y-2">
                            <div className="grid grid-cols-4 gap-2">
                                <div>
                                    <Label htmlFor="educationLevel" className="text-xs">Trình độ học vấn</Label>
                                    <Input
                                        id="educationLevel"
                                        value={formData.educationLevel || ""}
                                        onChange={(e) => setFormData(prev => ({ ...prev, educationLevel: e.target.value || undefined }))}
                                        placeholder="Đại học, Cao đẳng"
                                        className="h-8 text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="educationMajor" className="text-xs">Chuyên ngành</Label>
                                    <Input
                                        id="educationMajor"
                                        value={formData.educationMajor || ""}
                                        onChange={(e) => setFormData(prev => ({ ...prev, educationMajor: e.target.value || undefined }))}
                                        placeholder="Quản trị kinh doanh"
                                        className="h-8 text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="educationSchool" className="text-xs">Tên trường</Label>
                                    <Input
                                        id="educationSchool"
                                        value={formData.educationSchool || ""}
                                        onChange={(e) => setFormData(prev => ({ ...prev, educationSchool: e.target.value || undefined }))}
                                        placeholder="Tên trường"
                                        className="h-8 text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="educationGraduationYear" className="text-xs">Năm tốt nghiệp</Label>
                                    <Input
                                        id="educationGraduationYear"
                                        type="number"
                                        value={formData.educationGraduationYear || ""}
                                        onChange={(e) => setFormData(prev => ({ ...prev, educationGraduationYear: e.target.value ? parseInt(e.target.value) : undefined }))}
                                        placeholder="2020"
                                        min="1950"
                                        max={new Date().getFullYear()}
                                        className="h-8 text-sm"
                                    />
                                </div>
                            </div>
                            <div className="grid grid-cols-3 gap-2">
                                <div>
                                    <Label htmlFor="yearsOfExperience" className="text-xs">Số năm kinh nghiệm</Label>
                                    <Input
                                        id="yearsOfExperience"
                                        type="number"
                                        value={formData.yearsOfExperience || ""}
                                        onChange={(e) => setFormData(prev => ({ ...prev, yearsOfExperience: e.target.value ? parseInt(e.target.value) : undefined }))}
                                        placeholder="Số năm"
                                        min="0"
                                        className="h-8 text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="linkedinUrl" className="text-xs">LinkedIn URL</Label>
                                    <Input
                                        id="linkedinUrl"
                                        type="url"
                                        value={formData.linkedinUrl || ""}
                                        onChange={(e) => setFormData(prev => ({ ...prev, linkedinUrl: e.target.value || undefined }))}
                                        placeholder="LinkedIn"
                                        className="h-8 text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="portfolioUrl" className="text-xs">Portfolio URL</Label>
                                    <Input
                                        id="portfolioUrl"
                                        type="url"
                                        value={formData.portfolioUrl || ""}
                                        onChange={(e) => setFormData(prev => ({ ...prev, portfolioUrl: e.target.value || undefined }))}
                                        placeholder="Portfolio"
                                        className="h-8 text-sm"
                                    />
                                </div>
                            </div>
                            <div>
                                <Label htmlFor="bio" className="text-xs">Tóm tắt về bản thân</Label>
                                <Textarea
                                    id="bio"
                                    value={formData.bio || ""}
                                    onChange={(e) => setFormData(prev => ({ ...prev, bio: e.target.value || undefined }))}
                                    placeholder="Mô tả ngắn gọn về kinh nghiệm và kỹ năng..."
                                    rows={2}
                                    className="text-sm"
                                />
                            </div>
                            <div className="grid grid-cols-3 gap-2">
                                <div>
                                    <Label htmlFor="skills" className="text-xs">Kỹ năng (phân cách bằng ;)</Label>
                                    <Textarea
                                        id="skills"
                                        value={formData.skills ? convertJSONArrayToDisplay(formData.skills) : ""}
                                        onChange={(e) => {
                                            const jsonValue = convertToJSONArray(e.target.value)
                                            setFormData(prev => ({ ...prev, skills: jsonValue }))
                                        }}
                                        placeholder="Giao tiếp; Bán hàng; ..."
                                        rows={2}
                                        className="text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="languages" className="text-xs">Ngôn ngữ (Ngôn ngữ: Mức độ)</Label>
                                    <Textarea
                                        id="languages"
                                        value={formData.languages ? convertLanguagesToDisplay(formData.languages) : ""}
                                        onChange={(e) => {
                                            const jsonValue = convertLanguagesToJSON(e.target.value)
                                            setFormData(prev => ({ ...prev, languages: jsonValue }))
                                        }}
                                        placeholder="Tiếng Anh: Trung cấp; ..."
                                        rows={2}
                                        className="text-sm"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="certifications" className="text-xs">Chứng chỉ & Thành tích (phân cách bằng ;)</Label>
                                    <Textarea
                                        id="certifications"
                                        value={formData.certifications ? convertJSONArrayToDisplay(formData.certifications) : ""}
                                        onChange={(e) => {
                                            const jsonValue = convertToJSONArray(e.target.value)
                                            setFormData(prev => ({ ...prev, certifications: jsonValue }))
                                        }}
                                        placeholder="Chứng chỉ bán hàng; Nhân viên của năm; ..."
                                        rows={2}
                                        className="text-sm"
                                    />
                                </div>
                            </div>
                        </CardContent>
                    </Card>
                </div>
            </div>
        </div>
    )
}

