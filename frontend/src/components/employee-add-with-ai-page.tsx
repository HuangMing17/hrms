"use client"

import { useState, useEffect, useRef } from "react"
import { ArrowLeft, Save, X, Upload, Sparkles, FileText } from "lucide-react"
import ReactCrop, { Crop, PixelCrop, makeAspectCrop } from "react-image-crop"
import "react-image-crop/dist/ReactCrop.css"
import { Card, CardContent, CardHeader, CardTitle } from "./ui/card"
import { Button } from "./ui/button"
import { Input } from "./ui/input"
import { Label } from "./ui/label"
import { Textarea } from "./ui/textarea"
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "./ui/select"
import { Alert, AlertDescription } from "./ui/alert"
import { Badge } from "./ui/badge"
import { employeeAPI, Employee, EmployeeStatus, Gender, MaritalStatus, CreateEmployeeRequest } from "../lib/api/employee"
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

interface EmployeeAddWithAIPageProps {
    onBack: () => void
    onSuccess: () => void
}

export function EmployeeAddWithAIPage({ onBack, onSuccess }: EmployeeAddWithAIPageProps) {
    const [loading, setLoading] = useState(false)
    const [parsing, setParsing] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const [file, setFile] = useState<File | null>(null)
    const [parsedData, setParsedData] = useState<any>(null)
    const [avatarFile, setAvatarFile] = useState<File | null>(null)
    const [avatarPreview, setAvatarPreview] = useState<string | null>(null)
    const [showCropModal, setShowCropModal] = useState(false)
    const [cvImageSrc, setCvImageSrc] = useState<string | null>(null)
    const [crop, setCrop] = useState<Crop>()
    const [completedCrop, setCompletedCrop] = useState<PixelCrop>()
    const [cropping, setCropping] = useState(false)
    const imgRef = useRef<HTMLImageElement>(null)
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

    useEffect(() => {
        loadDepartments()
        loadWorkShifts()
        loadPositions()
        loadEmployees()
    }, [])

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

    const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const selectedFile = e.target.files?.[0]
        if (selectedFile) {
            // Validate file type: PDF, PNG, JPG, JPEG
            const allowedTypes = [
                'application/pdf',
                'image/png',
                'image/jpeg',
                'image/jpg'
            ]
            const allowedExtensions = ['.pdf', '.png', '.jpg', '.jpeg']
            
            const isValidType = allowedTypes.includes(selectedFile.type) || 
                               allowedExtensions.some(ext => selectedFile.name.toLowerCase().endsWith(ext))
            
            if (!isValidType) {
                setError("Vui lòng chọn file PDF, PNG, JPG hoặc JPEG")
                return
            }
            setFile(selectedFile)
            setError(null)
        }
    }

    // Function để mở crop modal từ preview avatar
    const handleEditAvatar = () => {
        if (!file) {
            setError("Không tìm thấy file CV gốc")
            return
        }

        // Tạo preview của CV image
        const reader = new FileReader()
        reader.onload = (e) => {
            setCvImageSrc(e.target?.result as string)
            
            // Nếu có avatarLocation từ AI, dùng nó làm crop ban đầu
            if (parsedData?.avatarLocation && parsedData.avatarLocation !== "NOT_FOUND") {
                const [x, y, width, height] = parsedData.avatarLocation.split(',').map(Number)
                setCrop({
                    unit: 'px',
                    x,
                    y,
                    width,
                    height,
                })
            } else {
                // Nếu không có avatarLocation, để user tự chọn
                setCrop(undefined)
            }
            
            setShowCropModal(true)
        }
        reader.readAsDataURL(file)
    }

    // Function để crop avatar với tọa độ user chỉ định
    const handleManualCrop = async () => {
        if (!completedCrop || !file || !imgRef.current) {
            setError("Vui lòng chọn vùng avatar")
            return
        }

        setCropping(true)
        setError(null)

        try {
            // Lấy kích thước thực của ảnh
            const naturalWidth = imgRef.current.naturalWidth
            const naturalHeight = imgRef.current.naturalHeight
            const displayWidth = imgRef.current.width
            const displayHeight = imgRef.current.height

            // Tính toán tọa độ trên ảnh gốc
            const scaleX = naturalWidth / displayWidth
            const scaleY = naturalHeight / displayHeight

            let x = Math.round(completedCrop.x * scaleX)
            let y = Math.round(completedCrop.y * scaleY)
            let width = Math.round(completedCrop.width * scaleX)
            let height = Math.round(completedCrop.height * scaleY)

            // Đảm bảo tọa độ không âm (backend sẽ tự điều chỉnh nếu vượt quá bounds)
            x = Math.max(0, x)
            y = Math.max(0, y)
            width = Math.max(1, width)
            height = Math.max(1, height)

            // Gửi tọa độ về backend, backend sẽ tự điều chỉnh nếu cần
            const avatarBase64 = await employeeAPI.cropAvatar(file, x, y, width, height)

            // Convert base64 to File
            const response = await fetch(avatarBase64)
            const blob = await response.blob()
            const avatarFile = new File([blob], 'avatar.jpg', { type: 'image/jpeg' })

            setAvatarFile(avatarFile)
            setAvatarPreview(avatarBase64)
            setShowCropModal(false)
            setCrop(undefined)
            setCompletedCrop(undefined)
            setCvImageSrc(null)
        } catch (err: any) {
            setError("Không thể crop avatar: " + err.message)
        } finally {
            setCropping(false)
        }
    }

    const handleParse = async () => {
        if (!file) {
            setError("Vui lòng chọn file CV/Resume")
            return
        }

        setParsing(true)
        setError(null)

        try {
            const result = await employeeAPI.parseCV(file)
            setParsedData(result)
            
            // Nếu có avatarLocation từ AI, hiển thị modal để user điều chỉnh
            if (result.avatarLocation && file && result.avatarLocation !== "NOT_FOUND") {
                // Tạo preview của CV image
                const reader = new FileReader()
                reader.onload = (e) => {
                    setCvImageSrc(e.target?.result as string)
                    // Parse avatarLocation để set crop ban đầu
                    const [x, y, width, height] = result.avatarLocation.split(',').map(Number)
                    setCrop({
                        unit: 'px',
                        x,
                        y,
                        width,
                        height,
                    })
                    setShowCropModal(true)
                }
                reader.readAsDataURL(file)
            }

            // Nếu đã có avatar cropped, hiển thị preview và cho phép điều chỉnh sau
            if (result.avatarImageBase64) {
                try {
                    // Convert base64 to File
                    const base64Data = result.avatarImageBase64
                    const response = await fetch(base64Data)
                    const blob = await response.blob()
                    const avatarFile = new File([blob], 'avatar.jpg', { type: 'image/jpeg' })
                    
                    setAvatarFile(avatarFile)
                    setAvatarPreview(base64Data) // Hiển thị preview
                } catch (err) {
                    console.warn('Failed to process avatar:', err)
                    // Không throw error, avatar là optional
                }
            }
            
            // Fill form with parsed data
            setFormData(prev => ({
                ...prev,
                firstName: result.firstName || "",
                lastName: result.lastName || "",
                email: result.email || "",
                phone: result.phone || "",
                address: result.address || "",
                birthDate: result.birthDate || "",
                nationalId: result.nationalId || "",
                gender: result.gender || Gender.MALE,
                maritalStatus: result.maritalStatus || MaritalStatus.SINGLE,
                educationLevel: result.educationLevel,
                educationMajor: result.educationMajor,
                educationSchool: result.educationSchool,
                educationGraduationYear: result.educationGraduationYear,
                yearsOfExperience: result.yearsOfExperience,
                previousExperience: result.previousExperience ? JSON.stringify(result.previousExperience) : undefined,
                skills: result.skills ? JSON.stringify(result.skills) : undefined,
                languages: result.languages ? JSON.stringify(result.languages) : undefined,
                certifications: result.certifications ? JSON.stringify(result.certifications) : undefined,
                bio: result.bio,
                linkedinUrl: result.linkedinUrl,
                portfolioUrl: result.portfolioUrl
            }))
        } catch (err: any) {
            setError(err.message || "Không thể phân tích CV. Vui lòng thử lại.")
        } finally {
            setParsing(false)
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

    const convertExperienceToDisplay = (jsonString?: string | null): string => {
        if (!jsonString || !jsonString.trim()) return ""
        try {
            const arr = JSON.parse(jsonString)
            if (Array.isArray(arr)) {
                return arr.map((item: any) => {
                    if (typeof item === 'object' && item.company) {
                        const parts = []
                        if (item.position) parts.push(item.position)
                        if (item.company) parts.push(`tại ${item.company}`)
                        if (item.duration) parts.push(`(${item.duration})`)
                        const header = parts.join(' ')
                        if (item.description) {
                            return `${header}\n${item.description}`
                        }
                        return header
                    } else {
                        return String(item)
                    }
                }).join('\n\n')
            }
        } catch {
            return jsonString
        }
        return ""
    }

    const convertExperienceToJSON = (value?: string | null): string | undefined => {
        if (!value || !value.trim()) return undefined
        // Parse từ format: "Vị trí tại Công ty (Thời gian)\nMô tả"
        const entries = value.split('\n\n').map(entry => entry.trim()).filter(entry => entry.length > 0)
        const items = entries.map(entry => {
            const lines = entry.split('\n')
            const header = lines[0] || ''
            const description = lines.slice(1).join('\n').trim() || undefined
            
            // Parse header: "Vị trí tại Công ty (Thời gian)"
            const match = header.match(/^(.+?)(?:\s+tại\s+(.+?))?(?:\s+\((.+?)\))?$/)
            if (match) {
                return {
                    position: match[1]?.trim() || undefined,
                    company: match[2]?.trim() || undefined,
                    duration: match[3]?.trim() || undefined,
                    description: description
                }
            }
            return {
                position: header || undefined,
                description: description
            }
        })
        if (items.length === 0) return undefined
        return JSON.stringify(items)
    }

    const handleSubmit = async () => {
        if (!formData.firstName.trim() || !formData.lastName.trim() || !formData.email.trim()) {
            setError("Vui lòng nhập đầy đủ thông tin bắt buộc")
            return
        }

        if (!formData.departmentId) {
            setError("Vui lòng chọn phòng ban trước khi tạo nhân viên")
            return
        }

        setLoading(true)
        setError(null)

        try {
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
            
            // Tạo nhân viên trước
            const newEmployee = await employeeAPI.createEmployee(payload)
            
            // Upload avatar nếu có
            if (avatarFile && newEmployee.id) {
                try {
                    await employeeAPI.uploadAvatar(newEmployee.id, avatarFile)
                    console.log("Avatar uploaded successfully")
                } catch (avatarErr: any) {
                    console.warn("Failed to upload avatar:", avatarErr.message)
                    // Không throw error, avatar là optional
                }
            }
            
            onSuccess()
        } catch (err: any) {
            setError(err.message || "Không thể tạo nhân viên")
        } finally {
            setLoading(false)
        }
    }

    return (
        <div className="h-full flex flex-col max-w-[95vw] mx-auto">
            {/* Header */}
            <div className="flex items-center justify-between mb-3 flex-shrink-0">
                <div className="flex items-center gap-3">
                    <Button variant="ghost" size="icon" onClick={onBack} className="h-8 w-8">
                        <ArrowLeft className="h-4 w-4" />
                    </Button>
                    <div className="flex items-center gap-2">
                        <Sparkles className="h-5 w-5 text-purple-500" />
                        <h1 className="text-2xl font-bold bg-gradient-to-r from-pink-500 to-purple-600 bg-clip-text text-transparent">
                            Thêm Nhân Viên với AI
                        </h1>
                    </div>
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
                        {loading ? 'Đang tạo...' : 'Tạo nhân viên'}
                    </Button>
                </div>
            </div>

            {/* Error Alert */}
            {error && (
                <Alert variant="destructive" className="mb-3 flex-shrink-0">
                    <AlertDescription className="text-sm">{error}</AlertDescription>
                </Alert>
            )}

            {/* CV Parser Section */}
            <Card className="mb-3 flex-shrink-0 shadow-vibrant hover-glow border-gradient">
                <CardHeader className="pb-3">
                    <CardTitle className="text-base flex items-center gap-2">
                        <Sparkles className="h-4 w-4 text-purple-500" />
                        Phân tích CV/Resume với AI
                    </CardTitle>
                </CardHeader>
                <CardContent className="space-y-3">
                    <div className="flex gap-3">
                        <div className="flex-1">
                            <Label htmlFor="cv-file" className="text-xs">Chọn file CV/Resume (PDF, PNG, JPG, JPEG)</Label>
                            <Input
                                id="cv-file"
                                type="file"
                                accept=".pdf,application/pdf,.png,image/png,.jpg,.jpeg,image/jpeg,image/jpg"
                                onChange={handleFileChange}
                                className="h-8 text-sm"
                            />
                        </div>
                        <Button
                            onClick={handleParse}
                            disabled={!file || parsing}
                            className="bg-gradient-to-r from-purple-500 to-pink-600 hover:from-purple-600 hover:to-pink-700 text-white h-8"
                        >
                            {parsing ? (
                                <>
                                    <FileText className="h-4 w-4 mr-2 animate-spin" />
                                    Đang phân tích...
                                </>
                            ) : (
                                <>
                                    <Sparkles className="h-4 w-4 mr-2" />
                                    Phân tích CV
                                </>
                            )}
                        </Button>
                    </div>
                    {parsedData && (
                        <div className="space-y-2">
                            <div className="flex items-center gap-2 text-sm text-green-600 dark:text-green-400">
                                <Badge variant="outline" className="bg-green-50 dark:bg-green-900">
                                    Đã phân tích thành công (Độ tin cậy: {Math.round(parsedData.confidence * 100)}%)
                                </Badge>
                            </div>
                            {avatarPreview && (
                                <div className="flex items-center gap-3 p-2 bg-gray-50 dark:bg-gray-800 rounded">
                                    <div className="flex items-center gap-3">
                                        <div className="relative">
                                        <img 
                                            src={avatarPreview} 
                                            alt="Avatar từ CV" 
                                            className="w-16 h-16 rounded-full object-cover border-2 border-purple-500"
                                        />
                                    <Button
                                        type="button"
                                                size="icon"
                                                variant="secondary"
                                        onClick={handleEditAvatar}
                                                className="absolute -bottom-1 -right-1 h-6 w-6 rounded-full shadow-md border border-white bg-white/90"
                                    >
                                                <Upload className="h-3 w-3 text-purple-600" />
                                    </Button>
                                        </div>
                                        <div>
                                            <p className="text-sm font-medium">Avatar đã trích xuất từ CV</p>
                                            <p className="text-xs text-muted-foreground">Sẽ được tự động thêm vào hồ sơ</p>
                                        </div>
                                    </div>
                                </div>
                            )}
                        </div>
                    )}
                </CardContent>
            </Card>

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
                                            {employees.map((emp) => (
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
                            <CardTitle className="text-base">Thông tin CV/Resume</CardTitle>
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
                                <Label htmlFor="previousExperience" className="text-xs">Kinh nghiệm làm việc</Label>
                                <Textarea
                                    id="previousExperience"
                                    value={formData.previousExperience ? convertExperienceToDisplay(formData.previousExperience) : ""}
                                    onChange={(e) => {
                                        const jsonValue = convertExperienceToJSON(e.target.value)
                                        setFormData(prev => ({ ...prev, previousExperience: jsonValue }))
                                    }}
                                    placeholder="Vị trí tại Công ty (Thời gian)&#10;Mô tả công việc..."
                                    rows={4}
                                    className="text-sm"
                                />
                                <p className="text-xs text-muted-foreground mt-1">
                                    Format: Mỗi kinh nghiệm cách nhau bởi dòng trống. Ví dụ: "Marketing Manager tại ABC Company (2016-2018)&#10;Mô tả công việc..."
                                </p>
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

            {/* Crop Modal */}
            {showCropModal && cvImageSrc && (
                <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
                    <Card className="w-full max-w-4xl max-h-[90vh] overflow-auto">
                        <CardHeader>
                            <div className="flex items-center justify-between gap-4">
                                <div>
                            <CardTitle>Điều chỉnh vùng avatar</CardTitle>
                            <p className="text-sm text-muted-foreground">
                                Kéo thả để chọn vùng avatar trên CV. AI đã đề xuất vùng màu xanh.
                            </p>
                                </div>
                                <Button
                                    onClick={handleManualCrop}
                                    disabled={cropping || !completedCrop}
                                >
                                    {cropping ? "Đang crop..." : "Xác nhận"}
                                </Button>
                            </div>
                        </CardHeader>
                        <CardContent className="space-y-4">
                            <div className="relative max-w-full overflow-auto">
                                <ReactCrop
                                    crop={crop}
                                    onChange={(c) => setCrop(c)}
                                    onComplete={(c) => setCompletedCrop(c)}
                                    aspect={1}
                                    minWidth={80}
                                    minHeight={80}
                                >
                                    <img
                                        ref={imgRef}
                                        src={cvImageSrc}
                                        alt="CV"
                                        className="max-w-full h-auto"
                                        onLoad={(e) => {
                                            if (crop && parsedData?.avatarLocation) {
                                                // Set initial crop từ avatarLocation nếu chưa có
                                                const img = e.currentTarget
                                                const [x, y, width, height] = parsedData.avatarLocation
                                                    .split(',').map(Number)
                                                
                                                // Tính scale
                                                const scaleX = img.naturalWidth / img.width
                                                const scaleY = img.naturalHeight / img.height
                                                
                                                if (!completedCrop) {
                                                    setCrop({
                                                        unit: 'px',
                                                        x: x / scaleX,
                                                        y: y / scaleY,
                                                        width: width / scaleX,
                                                        height: height / scaleY,
                                                    })
                                                }
                                            }
                                        }}
                                    />
                                </ReactCrop>
                            </div>
                            
                            <div className="flex justify-end gap-2">
                                <Button
                                    variant="outline"
                                    onClick={() => {
                                        setShowCropModal(false)
                                        setCvImageSrc(null)
                                        setCrop(undefined)
                                        setCompletedCrop(undefined)
                                    }}
                                >
                                    Hủy
                                </Button>
                            </div>
                        </CardContent>
                    </Card>
                </div>
            )}
        </div>
    )
}

