"""Generate ShiJi technical report and project intro Word documents."""
from docx import Document
from docx.shared import Inches, Pt, Cm, RGBColor, Emu
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.enum.section import WD_ORIENT
from docx.oxml.ns import qn, nsdecls
from docx.oxml import parse_xml, OxmlElement
import os

DESKTOP = os.path.join(os.environ['USERPROFILE'], 'Desktop')

# ── colour palette ──────────────────────────────────────────────
C_PRIMARY   = RGBColor(0x1B, 0x5E, 0x20)   # dark green
C_SECONDARY = RGBColor(0x2E, 0x7D, 0x32)   # medium green
C_ACCENT    = RGBColor(0xE6, 0x5C, 0x00)   # orange  (vision statement)
C_MUTED     = RGBColor(0x66, 0x66, 0x66)   # grey
C_LIGHT     = RGBColor(0x99, 0x99, 0x99)
C_WHITE     = RGBColor(0xFF, 0xFF, 0xFF)
# hex strings (for OxmlElement shading attributes)
H_PRIMARY   = '1B5E20'
H_SECONDARY = '2E7D32'
H_CODE_BG   = 'F0F4F0'
H_HEADER_BG = '1B5E20'   # same as primary (header text is white)
H_ROW_ALT   = 'F5FAF5'
H_DIVIDER   = 'C8E6C9'
H_HIGHLIGHT = 'E8F5E9'

# ── helpers ─────────────────────────────────────────────────────

def _set_font(run, name='微软雅黑', size=None, bold=None, color=None, italic=None):
    """Ensure both western and East-Asian font slots are set."""
    run.font.name = name
    rPr = run._r.get_or_add_rPr()
    rFonts = rPr.find(qn('w:rFonts'))
    if rFonts is None:
        rFonts = OxmlElement('w:rFonts')
        rPr.insert(0, rFonts)
    rFonts.set(qn('w:eastAsia'), name)
    if size:    run.font.size = size
    if bold is not None: run.font.bold = bold
    if color:   run.font.color.rgb = color
    if italic is not None: run.font.italic = italic


def _add_run(para, text, **kwargs):
    """Add a run with font already set."""
    r = para.add_run(text)
    _set_font(r, **kwargs)
    return r


def set_cell_shading(cell, color):
    shading = OxmlElement('w:shd')
    shading.set(qn('w:fill'), color)
    shading.set(qn('w:val'), 'clear')
    cell._tc.get_or_add_tcPr().append(shading)


def set_cell_font(cell, size=Pt(10), bold=False):
    for p in cell.paragraphs:
        for r in p.runs:
            _set_font(r, size=size, bold=bold)


def add_page_border(doc):
    """Light green page border for all pages."""
    for section in doc.sections:
        sectPr = section._sectPr
        pgBorders = OxmlElement('w:pgBorders')
        pgBorders.set(qn('w:offsetFrom'), 'page')
        for edge in ('top', 'left', 'bottom', 'right'):
            el = OxmlElement(f'w:{edge}')
            el.set(qn('w:val'), 'single')
            el.set(qn('w:sz'), '4')
            el.set(qn('w:space'), '4')
            el.set(qn('w:color'), 'C8E6C9')
            pgBorders.append(el)
        sectPr.append(pgBorders)


def add_horizontal_rule(doc):
    """Insert a thin green horizontal line."""
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(12)
    pPr = p._p.get_or_add_pPr()
    pBdr = OxmlElement('w:pBdr')
    bottom = OxmlElement('w:bottom')
    bottom.set(qn('w:val'), 'single')
    bottom.set(qn('w:sz'), '6')
    bottom.set(qn('w:space'), '4')
    bottom.set(qn('w:color'), 'C8E6C9')
    pBdr.append(bottom)
    pPr.append(pBdr)


def add_styles(doc):
    """Normal + heading styles, all Microsoft YaHei."""
    for s in ['Normal', 'Heading 1', 'Heading 2', 'Heading 3', 'List Bullet']:
        try:
            style = doc.styles[s]
        except KeyError:
            continue
        font = style.font
        font.name = '微软雅黑'
        try:
            style.element.rPr.rFonts.set(qn('w:eastAsia'), '微软雅黑')
        except Exception:
            pass

    style = doc.styles['Normal']
    style.font.size = Pt(11)
    style.paragraph_format.line_spacing = 1.35
    style.paragraph_format.space_after = Pt(6)

    h1 = doc.styles['Heading 1']
    h1.font.size = Pt(22); h1.font.bold = True; h1.font.color.rgb = C_PRIMARY
    h1.paragraph_format.space_before = Pt(28)
    h1.paragraph_format.space_after = Pt(12)

    h2 = doc.styles['Heading 2']
    h2.font.size = Pt(15); h2.font.bold = True; h2.font.color.rgb = C_SECONDARY
    h2.paragraph_format.space_before = Pt(20)
    h2.paragraph_format.space_after = Pt(8)

    h3 = doc.styles['Heading 3']
    h3.font.size = Pt(13); h3.font.bold = True; h3.font.color.rgb = C_PRIMARY
    h3.paragraph_format.space_before = Pt(14)
    h3.paragraph_format.space_after = Pt(6)

    # list bullet
    try:
        lb = doc.styles['List Bullet']
        lb.font.size = Pt(11)
        lb.paragraph_format.left_indent = Cm(0.8)
        lb.paragraph_format.space_after = Pt(2)
    except KeyError:
        pass


def add_body(doc, text):
    """Standard body paragraph."""
    p = doc.add_paragraph(text)
    for r in p.runs:
        _set_font(r)
    return p


def add_bullet(doc, text, indent_level=0):
    """Single bullet point."""
    p = doc.add_paragraph(text, style='List Bullet')
    if indent_level > 0:
        p.paragraph_format.left_indent = Cm(0.8 + indent_level * 0.6)
    for r in p.runs:
        _set_font(r)
    return p


def add_code_block(doc, text):
    """Monospace code block with light-green background."""
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(6)
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.left_indent = Cm(0.8)
    p.paragraph_format.line_spacing = 1.2
    r = p.add_run(text)
    _set_font(r, name='Consolas', size=Pt(9), color=RGBColor(0x2E, 0x3B, 0x2E))
    # background
    pPr = p._p.get_or_add_pPr()
    shd = OxmlElement('w:shd')
    shd.set(qn('w:fill'), H_CODE_BG)
    shd.set(qn('w:val'), 'clear')
    pPr.append(shd)
    return p


def add_highlight_box(doc, text, color='E8F5E9'):
    """Highlighted callout box."""
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(8)
    p.paragraph_format.space_after = Pt(8)
    p.paragraph_format.left_indent = Cm(0.5)
    p.paragraph_format.right_indent = Cm(0.5)
    r = p.add_run(text)
    _set_font(r, size=Pt(11), bold=True, color=C_PRIMARY)
    pPr = p._p.get_or_add_pPr()
    shd = OxmlElement('w:shd')
    shd.set(qn('w:fill'), color)
    shd.set(qn('w:val'), 'clear')
    pPr.append(shd)
    # border
    pBdr = OxmlElement('w:pBdr')
    for edge in ('top', 'left', 'bottom', 'right'):
        el = OxmlElement(f'w:{edge}')
        el.set(qn('w:val'), 'single')
        el.set(qn('w:sz'), '6')
        el.set(qn('w:space'), '4')
        el.set(qn('w:color'), H_DIVIDER)
        pBdr.append(el)
    pPr.append(pBdr)
    return p


def add_table_with_header(doc, headers, rows, col_widths=None):
    """Styled table: green header, alternating rows."""
    table = doc.add_table(rows=1 + len(rows), cols=len(headers))
    table.style = 'Table Grid'
    table.autofit = True
    # header
    for i, h in enumerate(headers):
        cell = table.rows[0].cells[i]
        p = cell.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        _add_run(p, h, size=Pt(10), bold=True, color=C_WHITE)
        set_cell_shading(cell, H_PRIMARY)
        p.paragraph_format.space_before = Pt(3)
        p.paragraph_format.space_after = Pt(3)
    # data rows
    for r_idx, row in enumerate(rows):
        for c_idx, val in enumerate(row):
            cell = table.rows[r_idx + 1].cells[c_idx]
            p = cell.paragraphs[0]
            _add_run(p, str(val), size=Pt(10))
            p.paragraph_format.space_before = Pt(2)
            p.paragraph_format.space_after = Pt(2)
            if r_idx % 2 == 0:
                set_cell_shading(cell, H_ROW_ALT)
    # column widths if provided
    if col_widths:
        for row in table.rows:
            for i, w in enumerate(col_widths):
                row.cells[i].width = w
    doc.add_paragraph()  # spacer
    return table


def new_page(doc):
    doc.add_page_break()


def make_cover(doc, title_text, subtitle_text, meta_lines, is_tech=True):
    """Centred cover page with branding."""
    # spacer to push content down
    for _ in range(6):
        doc.add_paragraph()

    # app name
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    _add_run(p, title_text, size=Pt(42), bold=True, color=C_PRIMARY)

    # subtitle
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    _add_run(p, subtitle_text, size=Pt(22), color=C_SECONDARY)

    doc.add_paragraph()

    # vision statement (orange)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    _add_run(p, '\U0001f511 让你的 Key 成为便捷生活的钥匙', size=Pt(17), bold=True, color=C_ACCENT)

    doc.add_paragraph()
    doc.add_paragraph()

    # tagline
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    _add_run(p, '一把 Key，解锁 AI 饮食记录的无限可能', size=Pt(13), italic=True, color=C_MUTED)

    doc.add_paragraph()
    doc.add_paragraph()

    # horizontal rule
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.left_indent = Cm(5)
    p.paragraph_format.right_indent = Cm(5)
    pPr = p._p.get_or_add_pPr()
    pBdr = OxmlElement('w:pBdr')
    bottom = OxmlElement('w:bottom')
    bottom.set(qn('w:val'), 'single')
    bottom.set(qn('w:sz'), '8')
    bottom.set(qn('w:space'), '6')
    bottom.set(qn('w:color'), H_DIVIDER)
    pBdr.append(bottom)
    pPr.append(pBdr)

    doc.add_paragraph()
    # meta info
    for line in meta_lines:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        _add_run(p, line, size=Pt(11), color=C_LIGHT)

    new_page(doc)


# ═══════════════════════════════════════════════════════════════════
#  TECHNICAL REPORT
# ═══════════════════════════════════════════════════════════════════

def make_technical_report():
    doc = Document()
    add_styles(doc)

    # page setup
    for section in doc.sections:
        section.top_margin = Cm(2.0)
        section.bottom_margin = Cm(2.0)
        section.left_margin = Cm(2.5)
        section.right_margin = Cm(2.5)

    add_page_border(doc)

    # ── Cover ──
    make_cover(doc,
        title_text='食记 (ShiJi)',
        subtitle_text='技术实现报告',
        meta_lines=['版本 v0.2.4  |  2026-08-06',
                    '开发者: MMHM  |  平台: Android 8.0+',
                    '许可证: Apache 2.0  |  100% 开源'])

    # ── Table of Contents ──
    doc.add_heading('目录', level=1)
    toc = [
        ('1.', '项目概述'),
        ('2.', '技术架构'),
        ('3.', 'AI 集成方案'),
        ('4.', '数据持久化设计'),
        ('5.', '安全设计'),
        ('6.', 'UI / UX 设计'),
        ('7.', '核心模块详解'),
        ('8.', '项目开发历程'),
        ('9.', '经验总结与反思'),
        ('10.', '未来展望'),
        ('', '附录'),
    ]
    for num, title in toc:
        p = doc.add_paragraph()
        _add_run(p, f'{num} {title}'.strip(), size=Pt(12), color=C_PRIMARY if not num else None)
        p.paragraph_format.space_after = Pt(4)
    new_page(doc)

    # ════════════════════════════════════════════════════
    # Chapter 1 — 项目概述
    # ════════════════════════════════════════════════════
    doc.add_heading('1. 项目概述', level=1)

    doc.add_heading('1.1 项目定位', level=2)
    add_body(doc,
        '食记 (ShiJi) 是一款 AI 驱动的饮食记录与健康追踪 Android 应用。'
        '核心理念是用户自主掌控 AI —— '
        '用户自备 API Key，应用直接与用户选择的 AI 厂商通信，'
        '所有数据纯本地存储，不经过任何中间服务器。')

    doc.add_heading('1.2 核心理念：让你的 Key 成为便捷生活的钥匙', level=2)
    add_body(doc,
        '食记的构建源于一个朴素的设想：在 AI 时代，每个人的 API Key 不应该只是一个技术工具，'
        '而应该成为开启便捷生活的一把钥匙。')
    add_highlight_box(doc,
        '一把 Key = \U0001f4f8 拍照识食 + ✍️ 语言记录 + \U0001f5e3️ 私人营养顾问 + \U0001f4ca 健康数据看板')
    add_body(doc,
        '这个设想贯穿了整个项目的架构设计：从三层安全存储确保 Key 的安全性，'
        '到统一适配层让一把 Key 自由切换多家厂商，再到上下文注入让 AI 真正「了解」你的饮食数据。'
        '每一个技术决策，都是为了让你手中的这把 Key 发挥最大价值——'
        '不是冷冰冰的 API 调用，而是真正融入日常生活的智能助手。')
    add_body(doc,
        '更重要的设计抉择是：这把钥匙完全由你掌控。你可以随时更换 Key 对应的厂商，'
        '可以从 DeepSeek 换到通义千问再换到自定义端点——就像换一把钥匙一样简单。'
        '你的数据留在本地，你的 Key 只在你和厂商之间传输，你的账单你自己控制。')

    doc.add_heading('1.3 设计哲学', level=2)
    add_table_with_header(doc,
        ['原则', '含义'],
        [
            ['用户自主', '用户自持 API Key，自己选模型，自己付账单'],
            ['模型中立', '不绑定任何厂商，统一适配层支持所有 OpenAI 兼容 API'],
            ['隐私优先', '全部数据本地存储，API Key 硬件级加密，照片不主动上传'],
            ['代码透明', '100% 开源 (Apache 2.0)，每行代码可审计'],
            ['降级优雅', 'AI 不可用时自动回退本地估算，不阻断核心流程'],
        ])

    doc.add_heading('1.4 技术栈', level=2)
    add_table_with_header(doc,
        ['类别', '技术', '版本'],
        [
            ['语言', 'Kotlin', '2.1.0'],
            ['UI 框架', 'Jetpack Compose + Material 3', 'BOM 2025.06.00'],
            ['架构模式', 'MVVM + Clean Architecture', '—'],
            ['依赖注入', 'Hilt', '2.52'],
            ['数据库', 'Room', '2.7.0'],
            ['偏好存储', 'DataStore', '1.1.1'],
            ['网络客户端', 'OkHttp', '4.12.0'],
            ['安全加密', 'Android Keystore + EncryptedSharedPreferences', '1.1.0-alpha06'],
            ['相机', 'CameraX', '1.4.1'],
            ['图片加载', 'Coil', '3.0.4'],
            ['序列化', 'Kotlinx Serialization', '1.7.3'],
            ['导航', 'Navigation Compose', '2.8.5'],
            ['最低 SDK', 'Android 8.0 (API 26)', '—'],
            ['目标 SDK', 'Android 15 (API 35)', '—'],
        ])

    # ════════════════════════════════════════════════════
    # Chapter 2 — 技术架构
    # ════════════════════════════════════════════════════
    doc.add_heading('2. 技术架构', level=1)

    doc.add_heading('2.1 多模块结构', level=2)
    add_body(doc, '项目采用 Gradle 多模块架构，将代码按职责划分为 9 个独立模块：')
    add_table_with_header(doc,
        ['模块', '路径', '职责'],
        [
            ['app', ':app', '主应用模块 — UI 层、DI、导航、主题'],
            ['core:common', ':core:common', '通用工具 — Result 封装、安全存储、工具函数'],
            ['core:data', ':core:data', '数据层 — Room 实体/DAO、DataStore、Repository'],
            ['core:ai', ':core:ai', 'AI 核心 — 适配器、配置、路由、用量追踪、Prompt 中心'],
            ['core:camera', ':core:camera', '相机封装 — ImageProcessor (EXIF + 压缩)'],
            ['core:voice', ':core:voice', '语音模块占位 (已废弃)'],
            ['feature:diet', ':feature:diet', '饮食功能模块 (预留扩展)'],
            ['feature:health', ':feature:health', '健康功能模块 (预留扩展)'],
            ['feature:settings', ':feature:settings', '设置功能模块 (预留扩展)'],
        ])

    doc.add_heading('2.2 分层架构', level=2)
    add_body(doc, '应用采用严格的三层 Clean Architecture 架构：')

    doc.add_heading('Presentation Layer — 展示层', level=3)
    add_bullet(doc, '20+ 个 Compose Screen，每个对应独立的 ViewModel')
    add_bullet(doc, 'MainViewModel 作为中央数据枢纽，持有跨页面共享的 StateFlow')
    add_bullet(doc, '使用 collectAsStateWithLifecycle 实现生命周期感知的响应式 UI')

    doc.add_heading('Domain Layer — 领域层', level=3)
    add_bullet(doc, 'AiServiceManager — AI 中央路由器，管理适配器实例和槽位选择')
    add_bullet(doc, 'AiConfigRepository — 三层存储协调器')
    add_bullet(doc, 'AdvisorContextBuilder — 从 Room 实时构建 AI 顾问上下文')
    add_bullet(doc, 'PortionConverter — 份量单位转换工具')

    doc.add_heading('Data Layer — 数据层', level=3)
    add_bullet(doc, 'Room 数据库 — 5 张核心表，DAO 返回 Flow 实现响应式查询')
    add_bullet(doc, 'DataStore — 用户偏好键值存储')
    add_bullet(doc, 'EncryptedKeyStore — Android Keystore 硬件加密 API Key')
    add_bullet(doc, 'DataExportManager — 全量数据 JSON 序列化与导入/导出')

    doc.add_heading('2.3 数据流设计', level=2)
    add_body(doc, '应用采用单向数据流 (Unidirectional Data Flow) 模式：')
    add_code_block(doc,
        'User Action → ViewModel.method() → Repository / DAO → Room DB\n'
        '                                                        ↓\n'
        'UI ← collectAsStateWithLifecycle() ← StateFlow ← Flow ← DAO')
    add_bullet(doc, 'Room Flow 自动刷新 — 数据库变更自动通过 Flow 推送至 UI，无需手动刷新')
    add_bullet(doc, 'StateFlow 热流 — ViewModel 持有 UI 状态，配置变更不丢失')
    add_bullet(doc, 'collectAsStateWithLifecycle — 生命周期感知，后台自动暂停收集')

    # ════════════════════════════════════════════════════
    # Chapter 3 — AI 集成方案
    # ════════════════════════════════════════════════════
    doc.add_heading('3. AI 集成方案', level=1)

    doc.add_heading('3.1 设计理念', level=2)
    add_body(doc,
        '食记不内置任何 AI 服务，不设后端代理。所有 AI 能力由用户自行配置的 API Key 驱动，'
        '应用直接与用户选择的模型厂商通信。这一设计的核心优势：')
    add_bullet(doc, '用户完全掌控 — 自己选模型、自己付账单、随时可更换厂商')
    add_bullet(doc, '隐私零泄露 — API Key 只在设备和厂商之间传输，不经过任何第三方')
    add_bullet(doc, '开源可审计 — 全部网络调用代码公开，任何人均可验证不存在密钥回传')

    doc.add_heading('3.2 支持厂商矩阵', level=2)
    add_table_with_header(doc,
        ['厂商', 'ID', '视觉', '默认文本模型', '默认视觉模型'],
        [
            ['DeepSeek', 'deepseek', '✘', 'deepseek-v4-flash', '—'],
            ['Kimi (Moonshot)', 'kimi', '✘', 'kimi-k2.6', '—'],
            ['通义千问 (Qwen)', 'qwen', '✔', 'qwen-plus', 'qwen-vl-plus'],
            ['智谱 GLM', 'glm', '✔', 'glm-4-flash', 'glm-4v'],
            ['自定义端点', 'custom', '✔', '用户指定', '用户指定'],
        ])

    doc.add_heading('3.3 统一适配器 — OpenAiCompatibleAdapter', level=2)
    add_body(doc,
        '所有厂商共用同一个 OpenAiCompatibleAdapter。'
        '这是整个 AI 层最重要的架构决策——避免了为每个厂商维护独立适配器的噩梦。'
        '因为所有主流厂商都使用 OpenAI 兼容的 /chat/completions 端点，'
        '差异仅在于 baseUrl 和 modelName，一个适配器即可全部覆盖。')

    doc.add_heading('核心特性一览', level=3)
    add_table_with_header(doc,
        ['特性', '实现方式'],
        [
            ['异步调用', 'OkHttp enqueue + suspendCancellableCoroutine — 真正可取消，不阻塞线程'],
            ['SSE 流式', 'callbackFlow + BufferedSource.readUtf8Line() — 逐行实时解析 data: 前缀'],
            ['视觉支持', '图片 Base64 → data:image/jpeg;base64,... — 放入 image_url content part'],
            ['推理模型兼容', 'contentOrNull 处理 null content；移除 temperature 参数'],
            ['错误分类', 'HTTP 状态码 → AiException 10 个子类 + 提取厂商错误消息'],
        ])

    doc.add_heading('3.4 AiException — 错误分类体系', level=2)
    add_body(doc,
        '这是提升用户体验的关键设计。传统做法是笼统显示「请求失败」，'
        '而 AiException 将错误精确分为 10 类，并自动从 OpenAI 标准错误信封 '
        '{"error": {"message": "..."}} 中提取厂商原始消息：')
    add_table_with_header(doc,
        ['异常类', '触发条件', '用户看到的消息示例'],
        [
            ['NotConfigured', '未配置 AI', '请先配置 AI API Key'],
            ['Unauthorized', '401 / 403', 'API Key 无效或已过期，请检查后重新配置'],
            ['QuotaExceeded', '429', 'API 调用次数受限或额度不足，请稍后再试'],
            ['BadRequest', '400', '请求被拒绝：max_tokens 参数必须在 1 到 4095 之间'],
            ['NotFound', '404', '接口地址或模型不存在，请检查配置'],
            ['ServerError', '5xx', 'AI 服务暂时不可用，请稍后再试'],
            ['Timeout', '超时', '请求超时，请检查网络后重试'],
            ['Network', '网络不通', '网络连接失败，请检查网络设置'],
            ['FeatureNotSupported', '功能不支持', '当前模型不支持拍照识别'],
            ['ParseError', '解析失败', 'AI 返回格式异常，请重试'],
        ])

    doc.add_heading('3.5 三层安全存储', level=2)
    add_body(doc, 'API Key 的存储采用独特的三层分离架构：')
    add_table_with_header(doc,
        ['层级', '存储介质', '存储内容', '安全属性'],
        [
            ['Layer 1', 'Room (AiProviderDao)', '提供商元数据 (名称 / URL / 模型)', '不含 Key，可安全导出'],
            ['Layer 2', 'EncryptedKeyStore', 'API Key — 仅此一层', 'Android Keystore AES-256 硬件加密'],
            ['Layer 3', 'DataStore (UserPreferences)', '槽位选择 (哪个提供商填聊天/视觉)', '不含 Key'],
        ])
    add_highlight_box(doc,
        '⚠️ 核心安全规则：API Key 永不触碰 Room 数据库、DataStore、应用日志或导出文件。')

    doc.add_heading('3.6 AI 顾问上下文注入', level=2)
    add_body(doc,
        'AI 对话的独特之处在于上下文注入。每次对话前，AdvisorContextBuilder '
        '从 Room 实时构建用户饮食上下文注入到 System Prompt：')
    add_bullet(doc, '今日已摄入热量 + 目标热量对比')
    add_bullet(doc, '本周日均摄入趋势')
    add_bullet(doc, '最新体重 + 目标类型（减脂 / 增肌 / 维持）')
    add_bullet(doc, '今日已吃的具体食物和分量')
    add_body(doc, '这使得 AI 的建议基于用户真实数据，而非泛泛而谈。')

    doc.add_heading('3.7 ResponseParser — 容错解析', level=2)
    add_body(doc, 'AI 的输出格式不稳定，ResponseParser 设计了多层容错策略：')
    add_table_with_header(doc,
        ['容错策略', '处理的真实场景'],
        [
            ['Markdown 去壳', 'AI 输出 ```json {...} ``` — 自动提取纯 JSON'],
            ['camelCase / snake_case 双支持', 'portionUnit 和 portion_unit 均可正确解析'],
            ['周围散文剥离', '「好的，这是分析结果：{...}」— 提取 JSON 部分'],
            ['低置信度过滤', 'confidence < 0.1 或空 items — 视为无食物'],
            ['空安全', 'contentOrNull 处理推理模型 {"content": null} 输出'],
        ])

    # ════════════════════════════════════════════════════
    # Chapter 4 — 数据持久化设计
    # ════════════════════════════════════════════════════
    doc.add_heading('4. 数据持久化设计', level=1)

    doc.add_heading('4.1 Room 数据库 — 5 张核心表', level=2)
    add_table_with_header(doc,
        ['表名', '用途', '关键字段'],
        [
            ['food_records', '饮食记录', 'mealType, recordDate, foodName, portion, calories,\nproteinGrams, carbsGrams, fatGrams, imageUri'],
            ['health_metrics', '健康指标 (统一)', 'type, date, value, unit — 体重/饮水/运动'],
            ['user_goals', '用户目标', 'goalType, dailyCalories, macros, targetWeight'],
            ['ai_providers', 'AI 提供商配置', 'displayName, baseUrl, models — 不含 Key'],
            ['cached_food_items', '个人食物库', 'name, per-serving macros, portion, unit'],
        ])

    doc.add_heading('4.2 响应式数据流', level=2)
    add_body(doc, 'Room DAO 返回 Kotlin Flow，数据变更自动推送至 UI：')
    add_bullet(doc, 'FoodRecordDao.getByDate(date) → Flow — 日历切换自动刷新饮食列表')
    add_bullet(doc, 'UserGoalDao.getGoal() → Flow — 目标修改即时反映到首页环形图')
    add_bullet(doc, 'CachedFoodDao.getAll() → Flow — 食物库增删即时更新')

    doc.add_heading('4.3 数据导入 / 导出', level=2)
    add_body(doc, '导出：Room → DataExportManager.collectAll() → JSON → getExternalFilesDir/ShiJi/*.fitness')
    add_body(doc, '导入：getExternalFilesDir/ShiJi/*.fitness → JSON 解析 → Room upsert')
    add_body(doc, '设计要点：')
    add_bullet(doc, '使用 getExternalFilesDir（非 filesDir）— 用户可通过文件管理器直接访问备份')
    add_bullet(doc, '导出自动清理旧 .fitness 文件，保持单文件最新')
    add_bullet(doc, '全量导出覆盖饮食记录、健康指标、目标、食物库、AI 配置（不含 Key）')

    # ════════════════════════════════════════════════════
    # Chapter 5 — 安全设计
    # ════════════════════════════════════════════════════
    doc.add_heading('5. 安全设计', level=1)

    doc.add_heading('5.1 API Key 保护链路', level=2)
    add_code_block(doc,
        '输入(UI) → EncryptedSharedPreferences → 内存(明文) → 网络请求(TLS)\n'
        '         (AES-256-GCM 加密)                    (仅发往用户配置的 baseUrl)\n'
        '\n'
        '永不进入: Room / DataStore / 日志 / 导出文件')
    add_body(doc, '技术链：')
    add_bullet(doc, 'MasterKey — Android Keystore 硬件级密钥生成 (AES256_GCM)')
    add_bullet(doc, 'EncryptedSharedPreferences — 双重加密：Key 用 AES256_SIV，Value 用 AES256_GCM')
    add_bullet(doc, 'OkHttp 日志关闭 BODY 级别 — 避免 API Key 意外输出到 logcat')

    doc.add_heading('5.2 开源审计', level=2)
    add_body(doc,
        '闭源应用要求用户「信任」它不会偷 Key，食记允许用户「验证」它不会。'
        '开源意味着任何人都可以通过 grep 确认：')
    add_bullet(doc, '✅ API Key 只发往用户配置的 baseUrl')
    add_bullet(doc, '✅ 不存在任何中间服务器地址')
    add_bullet(doc, '✅ EncryptedKeyStore 加密链路完整可查')
    add_bullet(doc, '✅ 导出文件不含 Key 字段')

    # ════════════════════════════════════════════════════
    # Chapter 6 — UI/UX 设计
    # ════════════════════════════════════════════════════
    doc.add_heading('6. UI / UX 设计', level=1)

    doc.add_heading('6.1 导航结构', level=2)
    add_body(doc, '底部 3 Tab 导航，覆盖全部功能入口：')
    add_table_with_header(doc,
        ['Tab', '一级页面', '二级页面'],
        [
            ['\U0001f3e0 首页', '首页看板', '拍照识食 / 文字记录 / 手动记录\n饮食日志 / 食物库'],
            ['\U0001f4ca 数据', '数据看板', '体重追踪 / 目标设定 / 饮水记录'],
            ['\U0001f464 我的', '个人中心', 'AI 顾问 / AI 配置 / 数据管理\n关于 / 隐私政策'],
            ['', '独立入口', '引导页 (首次启动)'],
        ])

    doc.add_heading('6.2 Material 3 自定义主题', level=2)
    add_body(doc, '基于 Material 3 的语义化色彩方案：')
    add_table_with_header(doc,
        ['语义色', '色值', '用途'],
        [
            ['BrandGreen', '#2E7D32', '主色调 — 进度条、日历标记、按钮'],
            ['BrandGreenLight', '#E8F5E9', '浅绿 — 日历高亮背景'],
            ['Calories', '#E65100', '橙红 — 热量环形图、汇总数字'],
            ['Protein', '#C2185B', '玫红 — 蛋白质相关'],
            ['Carbs', '#F9A825', '琥珀 — 碳水相关'],
            ['Fat', '#0277BD', '天蓝 — 脂肪 + 饮水相关'],
        ])
    add_body(doc, '支持浅色 / 深色模式，可跟随系统或手动切换。')

    doc.add_heading('6.3 关键 UI 组件', level=2)
    add_table_with_header(doc,
        ['组件', '技术实现', '特性'],
        [
            ['CaloriesRing', 'Canvas drawArc', '环形进度条，中心显示摄入/目标数字'],
            ['WaterProgressBar', 'Canvas drawRect', '垂直进度，底→顶填充，白波高光'],
            ['RecordCalendar', 'LazyVerticalGrid 6×7', '绿色高亮有记录日，首页与日志共享'],
            ['EditableFoodCard', 'OutlinedTextField', '全部营养字段可编辑'],
            ['StreamingText', 'AnimatedVisibility + alpha', 'AI 流式输出 + ▍ 光标动画'],
        ])

    # ════════════════════════════════════════════════════
    # Chapter 7 — 核心模块详解
    # ════════════════════════════════════════════════════
    doc.add_heading('7. 核心模块详解', level=1)

    doc.add_heading('7.1 MainViewModel — 中央数据枢纽', level=2)
    add_body(doc, '作为 Navigation 层的唯一数据源，12 个 StateFlow 覆盖全部页面需求：')
    add_table_with_header(doc,
        ['数据域', 'StateFlow', '来源'],
        [
            ['日期与饮食', 'currentDate / currentDateRecords / weekRecords', 'FoodRecordDao Flow'],
            ['健康数据', 'userGoal / latestWeight / waterMl / waterGoal', 'UserGoalDao + HealthMetricDao'],
            ['食物库', 'cachedFoods', 'CachedFoodDao Flow'],
            ['AI 用量', 'aiUsageSummary', 'AiUsageTracker'],
            ['用户设置', 'userName / userAvatar / isDarkTheme / onboardingDone', 'UserPreferences DataStore'],
            ['日历标记', 'last60DaysWithRecords', 'FoodRecordDao.getDistinctDatesWithRecords()'],
        ])

    doc.add_heading('7.2 CameraScreen — 拍照识食全链路', level=2)
    add_code_block(doc,
        'CameraX PreviewView → ImageCapture.takePicture()\n'
        '  → ImageProcessor (EXIF 旋转修正 + 压缩 ≤ 2MB)\n'
        '  → 照片确认页\n'
        '  → OpenAiCompatibleAdapter.analyzeFoodImage()\n'
        '  → ResponseParser 解析 JSON\n'
        '  → EditableFoodCard 列表\n'
        '  → 加入食物库 / 选择餐次 / 保存到 Room')
    add_body(doc, 'ImageProcessor 职责：EXIF 方向读取 + 旋转矩阵修正 + inSampleSize 缩放 + JPEG 压缩质量自适应。')

    doc.add_heading('7.3 AiChatScreen — 流式对话', level=2)
    add_bullet(doc, '上下文注入 — AdvisorContextBuilder 从 Room 构建用户饮食上下文 → System Prompt')
    add_bullet(doc, '流式 SSE — callbackFlow 逐行接收 → emit() 更新 UI → 支持中途取消')
    add_bullet(doc, '20 条历史窗口 — 超出自动裁剪最旧消息')
    add_bullet(doc, '重试机制 — 保留最后一条用户消息重新请求')

    doc.add_heading('7.4 三种记录入口对比', level=2)
    add_table_with_header(doc,
        ['入口', '输入方式', 'AI 参与', '确认流程'],
        [
            ['\U0001f4f8 拍照识食', '相机 / 相册照片', '视觉分析 → 结构化 JSON', '可编辑确认页'],
            ['✍️ 文字记录', '自然语言描述', '语义解析 → 结构化 JSON', '可编辑确认页'],
            ['✋ 手动记录', '表单填写', '无', '直接入库'],
        ])

    # ════════════════════════════════════════════════════
    # Chapter 8 — 项目开发历程
    # ════════════════════════════════════════════════════
    doc.add_heading('8. 项目开发历程', level=1)

    doc.add_heading('8.1 版本迭代 (v0.1.0 → v0.2.4)', level=2)
    add_table_with_header(doc,
        ['版本', '主要变更'],
        [
            ['v0.1.0', '多模块 Gradle 项目初始化 · Hilt DI · Room 数据库 · Material 3 主题'],
            ['v0.1.1 – v0.1.6', '三 Tab 导航 · 手动记录 · 食物库 · 饮食日志 · 目标设定 · 数据看板'],
            ['v0.1.7', 'AI 集成核心 — OpenAiCompatibleAdapter · AiServiceManager · 拍照识食 · 文字解析'],
            ['v0.1.8 – v0.1.9', 'AI 对话 · SSE 流式输出 · AI 配置页 · API Key 加密存储'],
            ['v0.2.0', '推理模型兼容 (null content + temperature) · 连接测试 · 错误分类 · 容错解析'],
            ['v0.2.1', 'Tab 式 AI 配置页 — 文本模型 / 视觉模型独立槽位'],
            ['v0.2.2', '食物确认页可编辑宏量营养素 · 手动记录加入食物库'],
            ['v0.2.3', '手动记录加入食物库复选框 · 引导页优化'],
            ['v0.2.4', '食物库改为每份存储 · 版本号同步 · 图标优化'],
        ])

    doc.add_heading('8.2 关键里程碑', level=2)
    milestones = [
        ('统一适配器', '5 家厂商共用一个 OpenAiCompatibleAdapter，消除为每个厂商维护独立适配器的冗余'),
        ('三层安全存储', 'Room(元数据) + EncryptedKeyStore(Key) + DataStore(选择) 各司其职，Key 永不落非加密盘'),
        ('SSE 实时流式', 'callbackFlow + BufferedSource 逐行读取，▍ 动画光标实现打字机效果'),
        ('推理模型兼容', 'contentOrNull 处理 null content；移除 temperature 参数，兼容 DeepSeek / Kimi 等推理模型'),
        ('三类入口共用确认', 'FoodConfirmContent 共享组件 — 一处修改，拍照/文字/手动三处受益'),
        ('真实数据导出', '从硬编码假数据 → 全量 Room 收集 + getExternalFilesDir 公开目录'),
        ('日历组件共享', 'RecordCalendar 在首页和饮食日志同时使用，高亮和选择逻辑一致'),
    ]
    for i, (title, desc) in enumerate(milestones, 1):
        p = doc.add_paragraph()
        _add_run(p, f'{i}. {title}', size=Pt(11), bold=True)
        _add_run(p, f' — {desc}', size=Pt(11), color=C_MUTED)

    # ════════════════════════════════════════════════════
    # Chapter 9 — 经验总结与反思
    # ════════════════════════════════════════════════════
    doc.add_heading('9. 经验总结与反思', level=1)

    doc.add_heading('9.1 做得好的决策', level=2)
    good = [
        ('单适配器多厂商', '避免为每个厂商维护独立适配器。仅需 ProviderCatalog 配置差异即可覆盖 5+ 厂商。'),
        ('三层安全存储', '元数据/密钥/偏好分开存储，导出时 Key 自动排除。这是安全设计的核心。'),
        ('MainViewModel 中央枢纽', '一个 ViewModel 持有跨页面 StateFlow，避免多 VM 状态同步的复杂性。'),
        ('Flow 驱动响应式 UI', 'Room DAO 返回 Flow，数据变更自动推送，无需手动刷新。collectAsStateWithLifecycle 保证生命周期安全。'),
        ('错误分类体系', '10 个 AiException 子类 + extractProviderMessage() 让用户看到真正有用的错误信息，而非笼统的「请求失败」。'),
    ]
    for title, desc in good:
        p = doc.add_paragraph()
        _add_run(p, f'✅ {title}', size=Pt(11), bold=True)
        _add_run(p, f' — {desc}', size=Pt(11), color=C_MUTED)

    doc.add_heading('9.2 AI 集成的技术踩坑', level=2)
    pitfalls = [
        ('推理模型 null content',
         'DeepSeek v4 和 Kimi k2.6 流式输出先发 {"content": null} 再发推理过程。'
         '用 contentOrNull（返回 Kotlin null）而非 JsonPrimitive.content（返回字符串 "null"）。'),
        ('temperature 参数不兼容',
         '推理模型拒绝非 1 的 temperature 值。解决方案：直接从请求体中移除 temperature，让各模型使用默认值。'),
        ('max_tokens 上限各异',
         'GLM-4-Flash 上限 4095。设置 2048 作为通用安全值覆盖所有厂商。'),
        ('模型名称变更',
         'DeepSeek 将 deepseek-chat 改名 deepseek-v4-flash。ProviderCatalog 需要及时跟进厂商更新。'),
    ]
    for title, desc in pitfalls:
        p = doc.add_paragraph()
        _add_run(p, f'⚠️ {title}', size=Pt(11), bold=True)
        _add_run(p, f' — {desc}', size=Pt(11), color=C_MUTED)

    doc.add_heading('9.3 Android 平台经验', level=2)
    android_tips = [
        ('CameraX EXIF 方向', '竖屏照片的 EXIF 旋转标记可能不正确，必须用 ExifInterface 读取方向并旋转修正。'),
        ('Adaptive Icon 边框', '前景 drawable inset 过大导致图标周围出现色差边框。使用 2dp inset 解决。'),
        ('公开文件目录', 'Android 11+ 上 filesDir 普通用户不可访问。备份文件必须放到 getExternalFilesDir。'),
        ('SpeechRecognizer 不可靠', '不同设备和 Android 版本上表现差异极大。MVP 阶段直接移除语音功能是务实选择。'),
    ]
    for title, desc in android_tips:
        p = doc.add_paragraph()
        _add_run(p, f'⚠️ {title}', size=Pt(11), bold=True)
        _add_run(p, f' — {desc}', size=Pt(11), color=C_MUTED)

    doc.add_heading('9.4 可以改进的', level=2)
    add_bullet(doc, 'MainViewModel 职责过多 — 后续可按功能域拆分为 DietViewModel、HealthViewModel、SettingsViewModel')
    add_bullet(doc, '缺少 Compose Preview 示例数据 — 影响 UI 开发迭代速度')
    add_bullet(doc, '单元测试覆盖率低 — Adapter / Parser / ViewModel 需要补充测试')
    add_bullet(doc, 'ProviderCatalog 静态硬编码 — 可改为从远程配置读取，及时跟进厂商模型变更')

    # ════════════════════════════════════════════════════
    # Chapter 10 — 未来展望
    # ════════════════════════════════════════════════════
    doc.add_heading('10. 未来展望', level=1)

    doc.add_heading('短期计划 (1–3 个月)', level=2)
    add_bullet(doc, 'Health Connect 集成 — 读取步数、心率、睡眠等数据')
    add_bullet(doc, '营养趋势图表 — Vico 库实现 7 / 30 / 90 天折线图')
    add_bullet(doc, 'Widget 桌面小组件 — 今日热量环形图 + 快捷记录入口')
    add_bullet(doc, '单元测试覆盖 — Adapter / Parser / ViewModel / Repository')

    doc.add_heading('中期计划 (3–6 个月)', level=2)
    add_bullet(doc, '多餐次模板 — 用户自定义餐次名称和时间范围')
    add_bullet(doc, 'AI 周报 — 每周自动分析饮食趋势，生成健康建议')
    add_bullet(doc, '营养成分详情 — 膳食纤维、饱和脂肪、糖分等')
    add_bullet(doc, 'Play Store 上架')

    doc.add_heading('长期愿景 (6–12 个月)', level=2)
    add_bullet(doc, 'AI 驱动的个性化饮食计划 — 基于长期数据 + 目标 + 偏好自动生成')
    add_bullet(doc, '食物图像数据库 — 累积用户照片 + AI 标注构建训练数据集')
    add_bullet(doc, '跨设备同步 — 用户可选的自建同步服务（保持隐私优先原则）')

    # ── Appendix ──
    new_page(doc)
    doc.add_heading('附录', level=1)

    doc.add_heading('A. 项目信息', level=2)
    add_table_with_header(doc,
        ['项目', '详情'],
        [
            ['应用名称', '食记 (ShiJi)'],
            ['包名', 'com.shiji.app'],
            ['版本', 'v0.2.4 (versionCode 1)'],
            ['许可证', 'Apache 2.0'],
            ['代码仓库', 'github.com/MMHM02/Shiji'],
            ['最低 Android', '8.0 (API 26)'],
            ['目标 Android', '15 (API 35)'],
            ['开发语言', 'Kotlin 2.1.0'],
            ['UI 框架', 'Jetpack Compose + Material 3'],
        ])

    doc.add_heading('B. 代码规模估算', level=2)
    add_table_with_header(doc,
        ['模块', '核心文件数', '职责'],
        [
            ['app UI 层', '~25', '全部页面 UI + 状态管理'],
            ['core:ai', '~10', '适配器 / 配置 / 路由 / 解析 / 用量追踪'],
            ['core:data', '~15', 'Room 实体 / DAO / 数据库 / DataStore / Repository'],
            ['core:common', '~5', 'Result 封装 / 安全存储 / 工具函数'],
            ['core:camera', '1', '图像预处理'],
            ['合计', '~60', '核心源文件'],
        ])

    doc.add_heading('C. 参考资源', level=2)
    refs = [
        'Jetpack Compose — developer.android.com/compose',
        'Room 数据库 — developer.android.com/training/data-storage/room',
        'Android Keystore — developer.android.com/privacy-and-security/keystore',
        'OpenAI Chat API — platform.openai.com/docs/api-reference/chat',
        'CameraX — developer.android.com/media/camera/camerax',
        '项目源码 — github.com/MMHM02/Shiji',
    ]
    for r in refs:
        add_bullet(doc, r)

    path = os.path.join(DESKTOP, '食记_技术实现报告.docx')
    doc.save(path)
    return path


# ═══════════════════════════════════════════════════════════════════
#  PROJECT INTRODUCTION
# ═══════════════════════════════════════════════════════════════════

def make_project_intro():
    doc = Document()
    add_styles(doc)

    for section in doc.sections:
        section.top_margin = Cm(2.0)
        section.bottom_margin = Cm(2.0)
        section.left_margin = Cm(2.5)
        section.right_margin = Cm(2.5)

    add_page_border(doc)

    # ── Cover ──
    make_cover(doc,
        title_text='\U0001f34d️ 食记',
        subtitle_text='ShiJi — AI 驱动的智能饮食记录助手',
        meta_lines=['版本 v0.2.4  |  2026 年 8 月',
                    '开发者: MMHM',
                    '100% 开源 · Apache 2.0'])

    # ════════════════════════════════════════════════════
    # 1. 产品简介
    # ════════════════════════════════════════════════════
    doc.add_heading('1. 产品简介', level=1)
    add_body(doc,
        '食记是一款面向注重健康饮食的现代人的 AI 智能饮食记录应用。'
        '它利用先进的 AI 视觉和自然语言技术，让你通过拍照、说话或打字就能轻松记录每一餐的营养数据，'
        '无需手动查询食物数据库或计算卡路里。')
    add_body(doc,
        '食记的诞生源于一个简单而深刻的设想：在 AI 时代，你的 API Key 不应该只是一个冷冰冰的技术凭证，'
        '而是应该成为开启便捷生活的一把钥匙。这把钥匙握在你手中——'
        '你决定用它连接哪个 AI 厂商，你控制它的开销，你掌握它的安全。'
        '食记所做的，是为这把钥匙打造一个最舒适、最安全、最智能的「家」。')
    add_body(doc,
        '与市面上其他饮食记录 App 不同，食记完全尊重你的隐私和数据主权：'
        '所有数据存储在你的手机本地，AI 功能由你自己提供的 API Key 驱动，'
        '你的饮食数据永远不会被上传到任何第三方服务器。更重要的是，食记 100% 开源，'
        '每一行代码都可以被审计——你不需要「相信」它安全，你可以「验证」它安全。')

    add_horizontal_rule(doc)

    # ════════════════════════════════════════════════════
    # 2. 核心功能
    # ════════════════════════════════════════════════════
    doc.add_heading('2. 核心功能', level=1)

    features = [
        ('\U0001f4f8 拍照识食 — 一拍即知',
         '拍下你的食物照片，AI 会自动识别所有食物项目，估算每项的热量和宏量营养素（蛋白质、碳水、脂肪）。'
         '支持中餐、西餐、混合菜肴、饮品等各类食物。识别结果可以在确认页自由编辑调整，'
         '也可以一键加入个人食物库方便日后快速复用。',
         'AI 视觉分析 + CameraX 实时拍照 + 图片自动压缩优化'),
        ('✍️ 文字记录 — 说出来就行',
         '只需用自然语言描述你吃了什么——「中午吃了一碗米饭、一份红烧肉、一杯奶茶」——'
         'AI 会自动解析出所有食物项目并估算营养数据。不需要精确计量，不需要翻食物数据库，'
         '像和朋友聊天一样轻松。',
         'NLP 语义解析 + 中文食物知识库 + 自动份量推断'),
        ('\U0001f5e3️ AI 饮食顾问 — 你的私人营养师',
         '与 AI 实时对话，获取个性化的饮食建议。AI 顾问了解你的今日摄入、目标体重、'
         '本周平均摄入和已吃食物——你问「我今天蛋白质够了吗？」，'
         '它知道你今天吃了什么，能给出针对性的回答，而不是泛泛而谈。支持流式实时输出，打字机效果。',
         'SSE 流式对话 + 用户饮食上下文注入 + 20 条历史记忆窗口'),
        ('\U0001f4ca 健康数据看板 — 一目了然',
         '首页直观展示今日热量摄入（环形进度条）、饮水进度、餐次列表。'
         '支持体重追踪（含趋势图，可切换 7 / 30 / 90 天）、目标设定（6 种预设 + 自定义宏量）、'
         '饮食日志按日期查看、食物营养汇总。',
         'Canvas 自定义绘图 + Room 响应式 Flow + Material 3 主题'),
        ('\U0001f4e6 个人食物库 — 越用越智能',
         '每次 AI 识别或手动录入的食物都可以加入个人食物库。'
         '下次遇到同样的食物，直接从食物库选择即可。支持搜索、编辑、删除，按每份营养值展示，直观易懂。',
         ''),
        ('\U0001f510 数据完全掌控',
         '所有数据纯本地存储，不上传任何服务器；API Key 采用 Android Keystore 硬件级加密；'
         '支持 JSON 格式全量数据导出/导入；可自由选择 AI 厂商；100% 开源可审计。',
         ''),
    ]
    for title, desc, tech in features:
        doc.add_heading(title, level=2)
        add_body(doc, desc)
        if tech:
            p = doc.add_paragraph()
            _add_run(p, '\U0001f4a1 技术亮点：', size=Pt(10), bold=True, color=C_SECONDARY)
            _add_run(p, tech, size=Pt(10), color=C_MUTED)

    add_horizontal_rule(doc)

    # ════════════════════════════════════════════════════
    # 3. 适合谁用
    # ════════════════════════════════════════════════════
    doc.add_heading('3. 适合谁用', level=1)
    add_table_with_header(doc,
        ['人群', '核心需求', '食记如何满足'],
        [
            ['\U0001f3c3 健身爱好者', '精确追踪每日蛋白质、碳水、脂肪摄入', '拍照/语音秒录入，AI 自动分解宏量营养素'],
            ['\U0001f957 减脂人士', '记录每餐热量，建立热量意识', 'AI 顾问给出个性化饮食建议，每日摄入一目了然'],
            ['\U0001f4f1 效率达人', '告别手动计算和翻食物数据库', '拍照即所得，说话即录入，3 秒完成记录'],
            ['\U0001f512 隐私敏感者', '数据完全本地，不受制于厂商', 'Keystore 加密 Key，纯本地存储，开源可审计'],
            ['\U0001f373 中餐为主的人', 'AI 理解中餐混合菜肴和中文份量', '支持「份/碗/盘/杯」等中文单位，中餐识别准确'],
            ['\U0001f916 AI 爱好者', '自由配置模型，探索 AI 应用场景', '5 家厂商自由切换，自定义端点，月均不到 1 元'],
        ])

    add_horizontal_rule(doc)

    # ════════════════════════════════════════════════════
    # 4. 为什么选择食记
    # ════════════════════════════════════════════════════
    doc.add_heading('4. 为什么选择食记', level=1)

    add_body(doc,
        '在 AI 时代，每个人都有能力拥有自己的「钥匙」——API Key。'
        '但有了钥匙之后呢？食记的设计目标，就是让这把钥匙真正发挥它的价值。')
    add_highlight_box(doc,
        '\U0001f511 一把 Key = \U0001f4f8 拍照识食 + ✍️ 语言记录 + \U0001f5e3️ 私人营养顾问 + \U0001f4ca 健康数据看板')
    add_body(doc,
        '食记相信：API Key 不应被束之高阁，不应被局限在开发者工具中。'
        '它应该是每一个普通人都能用来改善生活的日常工具——就像家门钥匙一样简单、自然、不可或缺。')

    doc.add_heading('对比传统饮食 App', level=2)
    add_table_with_header(doc,
        ['对比维度', '传统 App (MyFitnessPal / 薄荷健康)', '食记'],
        [
            ['记录方式', '手动搜索食物数据库', '拍照 / 说话 / 打字，AI 自动识别'],
            ['中餐支持', '弱，多为西餐数据', '强，AI 理解中餐和中文份量描述'],
            ['数据隐私', '上传到厂商服务器', '100% 本地存储'],
            ['AI 功能', '无或订阅付费', '自持 API Key，按量付费，月均不到 1 元'],
            ['代码透明度', '闭源，不可审计', '开源 (Apache 2.0)，全部可查'],
            ['价格', '免费版功能受限', '完全免费使用，只需自备 AI Key'],
        ])

    add_horizontal_rule(doc)

    # ════════════════════════════════════════════════════
    # 5. 快速开始
    # ════════════════════════════════════════════════════
    doc.add_heading('5. 快速开始', level=1)

    doc.add_heading('第一步：配置 AI (1 分钟)', level=2)
    add_body(doc,
        '在「我的 → AI 配置」中，选择一个 AI 厂商（推荐 DeepSeek 入门，性价比最高），'
        '填入你的 API Key，点击测试连接。支持配置独立的文本模型和视觉模型。')
    add_bullet(doc, 'DeepSeek API Key 获取：platform.deepseek.com → API Keys → 创建 → 复制')
    add_bullet(doc, '费用参考：日常使用月均不到 1 元人民币（约 0.1 美元）')

    doc.add_heading('第二步：开始记录', level=2)
    add_bullet(doc, '拍照 — 首页点击相机图标 → 拍照或选图 → AI 分析 → 确认保存')
    add_bullet(doc, '说话 — 首页点击麦克风图标 → 描述吃了什么 → AI 解析 → 确认保存')
    add_bullet(doc, '打字 — 首页点击键盘图标 → 填写食物信息 → 保存')
    add_bullet(doc, '对话 — 我的 → AI 顾问 → 聊你的饮食问题')

    doc.add_heading('第三步：查看数据', level=2)
    add_bullet(doc, '首页看板 — 今日热量环形图 + 饮水进度 + 餐次列表')
    add_bullet(doc, '数据页 — 体重趋势图 + 目标管理')
    add_bullet(doc, '饮食日志 — 按日期回看历史记录')

    add_horizontal_rule(doc)

    # ════════════════════════════════════════════════════
    # 6. 技术亮点
    # ════════════════════════════════════════════════════
    doc.add_heading('6. 技术亮点一览', level=1)
    add_table_with_header(doc,
        ['亮点', '说明', '对用户的意义'],
        [
            ['多模型统一适配', '一套代码适配所有 OpenAI 兼容 API', '5 家厂商自由切换，不受制于单一厂商'],
            ['三层安全存储', 'Room + Keystore + DataStore 分离', 'API Key 硬件级加密，永不泄露'],
            ['SSE 实时流式', 'callbackFlow 真流式输出', '打字机效果 + 动画光标，对话体验流畅'],
            ['推理模型兼容', '自动处理 null content / temperature', 'DeepSeek / Kimi 等推理模型完美运行'],
            ['上下文注入', 'AI 看到你的真实饮食数据', '建议有据可依，非泛泛而谈'],
            ['响应式 UI', 'Room Flow → StateFlow → Compose', '数据变更自动刷新，无需手动操作'],
            ['容错解析', 'AI 输出格式波动自愈', '即便 AI 输出不规范，也能正确解析'],
            ['公开备份', 'getExternalFilesDir 公开目录', '文件管理器直接访问备份文件'],
        ])

    add_horizontal_rule(doc)

    # ════════════════════════════════════════════════════
    # 7. 主要界面
    # ════════════════════════════════════════════════════
    doc.add_heading('7. 主要界面一览', level=1)
    screens = [
        ('\U0001f3e0 首页看板', '热量环形进度图 + 饮水进度条 + 今日饮食列表 + 快捷入口 + 日历切换'),
        ('\U0001f4f8 拍照识食', 'CameraX 实时预览 + 拍照 / 选图 + AI 分析加载 + 可编辑食物卡片确认页'),
        ('✍️ 文字记录', '自然语言输入 + AI 解析 + 食物确认编辑 + 加入食物库'),
        ('\U0001f5e3️ AI 顾问', '流式对话 + 用户上下文注入 + 推荐问题 + 历史消息滚动 + 重试 / 停止'),
        ('\U0001f4cb 饮食日志', '日历选择 + 按餐次分组 + 营养汇总 + 饮水记录'),
        ('⛏️ 体重追踪', '最新体重卡片 + Canvas 趋势图 + 7 / 30 / 90 天筛选 + 历史列表'),
        ('\U0001f3af 目标设定', '6 种预设目标 + 自定义宏量营养素 + 体重预填'),
        ('\U0001f4e6 个人食物库', '搜索过滤 + 每份营养值展示 + 添加 / 删除'),
        ('⚙️ AI 配置', '文本 / 视觉双选项卡 + 提供商选择 + Key 加密输入 + 连接测试'),
        ('\U0001f4c2 数据管理', 'JSON 导出 / 导入 + 备份路径展示'),
    ]
    for name, desc in screens:
        p = doc.add_paragraph()
        _add_run(p, name, size=Pt(12), bold=True, color=C_SECONDARY)
        p = doc.add_paragraph()
        _add_run(p, desc, size=Pt(11), color=C_MUTED)
        p.paragraph_format.left_indent = Cm(0.5)

    add_horizontal_rule(doc)

    # ════════════════════════════════════════════════════
    # 8. 获取方式
    # ════════════════════════════════════════════════════
    doc.add_heading('8. 获取方式', level=1)
    add_table_with_header(doc,
        ['方式', '说明'],
        [
            ['GitHub Release', 'github.com/MMHM02/Shiji/releases — 下载最新 APK 直接安装'],
            ['源码构建', 'git clone + Android Studio 打开 → Build APK'],
            ['系统要求', 'Android 8.0 (API 26) 及以上，存储空间约 50 MB'],
        ])

    # ════════════════════════════════════════════════════
    # 9. 开源承诺
    # ════════════════════════════════════════════════════
    doc.add_heading('9. 开源承诺', level=1)
    add_body(doc,
        '食记以 Apache 2.0 许可证在 GitHub 上完全开源。这意味着：')
    add_bullet(doc, '所有源代码公开可查看')
    add_bullet(doc, '可以自行构建和修改')
    add_bullet(doc, '可以审计安全性和隐私保护')
    add_bullet(doc, '欢迎提交 Issue 和 Pull Request')
    add_body(doc,
        '我们相信，健康数据管理工具的信任基础是透明。'
        '闭源应用让你「相信」它安全，开源应用让你「验证」它安全。')

    # ════════════════════════════════════════════════════
    # 10. 联系与反馈
    # ════════════════════════════════════════════════════
    doc.add_heading('10. 联系与反馈', level=1)
    add_bullet(doc, 'GitHub Issues — github.com/MMHM02/Shiji/issues — 报告 bug 或提建议')
    add_bullet(doc, '开发者：MMHM')
    add_bullet(doc, '许可证：Apache 2.0')

    doc.add_paragraph()
    doc.add_paragraph()
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    _add_run(p, '—— 食记 · 让每一餐都有数 ——', size=Pt(14), italic=True, color=C_SECONDARY)

    path = os.path.join(DESKTOP, '食记_作品介绍.docx')
    doc.save(path)
    return path


# ═══════════════════════════════════════════════════════════════════

if __name__ == '__main__':
    import sys
    sys.stdout.reconfigure(encoding='utf-8')
    print('Generating technical report...')
    tp = make_technical_report()
    print(f'  [OK] {tp}')
    print('Generating project intro...')
    ip = make_project_intro()
    print(f'  [OK] {ip}')
    print('\nDone. Both documents saved to desktop.')
