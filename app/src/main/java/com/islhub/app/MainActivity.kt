package com.islhub.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var screenHost: FrameLayout
    private lateinit var status: TextView
    private lateinit var codeInput: EditText
    private lateinit var validateButton: Button
    private lateinit var appsContainer: LinearLayout
    private lateinit var downloadProgress: ProgressBar
    private lateinit var downloadPercent: TextView
    private lateinit var downloadTitle: TextView
    private lateinit var downloadDescription: TextView
    private var activationToken: String? = null
    private var activeApps: List<HubApi.HubApp> = emptyList()
    private var pendingInstallUri: Uri? = null
    private var pendingDownloadAppName: String? = null
    private var pendingDownloadUrl: String? = null
    private var validationInProgress = false
    private var isFormattingCode = false
    private var downloadTotalBytes = -1L
    private var downloadCompleted = false

    private val everycineMobileUrl = "https://github.com/isaacsilvabsb-a11y/Unitv/releases/download/apps-2026-09-17/EveryCineCel.apk"
    private val veloplayMobileUrl = "https://github.com/isaacsilvabsb-a11y/Unitv/releases/download/apps-2026-09-17/veloplayCel.apk"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 9, 20)
        window.navigationBarColor = Color.rgb(5, 9, 20)
        buildShell()
        checkForUpdates()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun matchWrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun buttonParams(height: Int = 60) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(height)).apply {
        topMargin = dp(7); bottomMargin = dp(7)
    }

    private fun buildShell() {
        val frame = FrameLayout(this)
        val backdrop = ImageView(this).apply {
            setImageResource(R.drawable.isl_hub_background)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = null
        }
        frame.addView(backdrop, FrameLayout.LayoutParams(-1, -1))
        frame.addView(View(this).apply { setBackgroundColor(0x77040A16) }, FrameLayout.LayoutParams(-1, -1))

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(26), dp(10), dp(26), dp(10))
        }
        frame.addView(column, FrameLayout.LayoutParams(-1, -1))
        column.addView(buildBrandHeader(), LinearLayout.LayoutParams(-1, dp(112)))
        screenHost = FrameLayout(this)
        column.addView(screenHost, LinearLayout.LayoutParams(-1, 0, 1f))
        column.addView(buildFooter(), matchWrap())
        setContentView(frame)
        showTokenScreen()
    }

    private fun buildBrandHeader(): View {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.isl_hub_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Logo ISL Hub"
        }
        row.addView(logo, LinearLayout.LayoutParams(dp(78), dp(78)).apply { marginEnd = dp(14) })
        val title = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        title.addView(TextView(this).apply {
            text = "ISL Hub"
            textSize = 31f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            letterSpacing = 0.025f
        })
        title.addView(TextView(this).apply {
            text = "SEU ACESSO, SEU APLICATIVO"
            textSize = 10f
            setTextColor(0xFFB8C8E8.toInt())
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = 0.12f
        })
        row.addView(title)
        return row
    }

    private fun buildFooter(): View {
        val version = packageManager.getPackageInfo(packageName, 0).versionName ?: "1.1.0"
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val updateIcon = ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.ic_update_check)
                contentDescription = "Procurar atualizações"
                setPadding(dp(7), dp(7), dp(7), dp(7))
                isClickable = true
                isFocusable = true
                setColorFilter(Color.WHITE)
                setOnClickListener { checkForUpdates(manual = true) }
                setOnFocusChangeListener { view, focused ->
                    view.alpha = if (focused) 1f else 0.72f
                    setColorFilter(if (focused) 0xFFFFC107.toInt() else Color.WHITE)
                }
                alpha = 0.72f
            }
            addView(updateIcon, LinearLayout.LayoutParams(dp(36), dp(36)))
            addView(TextView(this@MainActivity).apply {
                text = "Desenvolvido por ISL PrimeTV   •   v$version"
                textSize = 11f
                setTextColor(0xFFD8E0F0.toInt())
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setPadding(0, dp(8), dp(4), dp(6))
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun panel(content: View): View {
        val wrapper = FrameLayout(this).apply {
            background = rounded(0xCC081322.toInt(), 22, 0x665A76A5.toInt(), 1)
            setPadding(dp(20), dp(16), dp(20), dp(16))
        }
        wrapper.addView(content, FrameLayout.LayoutParams(-1, -1))
        return wrapper
    }

    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT, width: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        if (width > 0) setStroke(dp(width), stroke)
    }

    private fun showTokenScreen() {
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        scroll.addView(content, FrameLayout.LayoutParams(-1, -1))
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        form.addView(TextView(this).apply {
            text = "VALIDAR TOKEN"
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }, matchWrap())
        form.addView(TextView(this).apply {
            text = "Digite o código recebido para liberar um aplicativo."
            textSize = 15f; setTextColor(0xFFC5D0E5.toInt()); gravity = Gravity.CENTER
            setPadding(dp(4), dp(7), dp(4), dp(20))
        }, matchWrap())
        status = TextView(this).apply {
            text = ""
            textSize = 14f
            setTextColor(0xFFFFB6A6.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(4), 0, dp(4), dp(8))
        }
        form.addView(status, matchWrap())
        codeInput = EditText(this).apply {
            hint = "Digite seu token"
            setHintTextColor(0xFF9BAAC4.toInt())
            setTextColor(Color.WHITE)
            textSize = 23f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            letterSpacing = 0.11f
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_DONE
            setSingleLine(true)
            setSelectAllOnFocus(true)
            setPadding(dp(14), dp(5), dp(14), dp(5))
            background = rounded(0xFF111D31.toInt(), 12, 0xFF6386C7.toInt(), 1)
            filters = arrayOf(android.text.InputFilter.AllCaps(), android.text.InputFilter.LengthFilter(14))
            contentDescription = "Digite ou cole o token de ativação"
        }
        codeInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(editable: android.text.Editable?) {
                if (isFormattingCode) return
                val chars = normalizeInput(editable?.toString().orEmpty())
                val formatted = formatToken(chars)
                if (editable?.toString() != formatted) {
                    isFormattingCode = true
                    codeInput.setText(formatted)
                    codeInput.setSelection(formatted.length)
                    isFormattingCode = false
                }
            }
        })
        form.addView(codeInput, LinearLayout.LayoutParams(-1, dp(62)).apply { topMargin = dp(4); bottomMargin = dp(12) })
        validateButton = actionButton("Validar Token")
        form.addView(validateButton, buttonParams(58))
        validateButton.setOnClickListener { onValidatePressed() }
        form.addView(TextView(this).apply {
            text = "Um token permite escolher somente um aplicativo."
            textSize = 12f; setTextColor(0xFFAEBBD2.toInt()); gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
        }, matchWrap())
        content.addView(panel(form), LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER; topMargin = dp(8); bottomMargin = dp(8)
        })
        screenHost.removeAllViews()
        screenHost.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        codeInput.requestFocus()
    }

    private fun normalizeInput(value: String): String {
        val uppercase = value.uppercase()
        val flat = uppercase.filter { it.isLetterOrDigit() }
        val withoutPrefix = if (uppercase.trim().startsWith("ISL-") || (flat.length == 9 && flat.startsWith("ISL"))) flat.drop(3) else flat
        return withoutPrefix.filter { it in "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" }.take(6)
    }

    private fun formatToken(code: String): String = when {
        code.isEmpty() -> ""
        code.length <= 3 -> "ISL-$code"
        else -> "ISL-${code.take(3)}-${code.drop(3)}"
    }

    private fun onValidatePressed() {
        val characters = normalizeInput(codeInput.text.toString())
        if (characters.length != 6) {
            status.text = "Digite os seis caracteres do token."
            codeInput.requestFocus()
            return
        }
        beginValidation(characters)
    }

    private fun checkForUpdates(manual: Boolean = false) {
        val currentVersion = packageManager.getPackageInfo(packageName, 0).versionName ?: "0.0.0"
        executor.execute {
            try {
                val update = HubApi.checkForUpdate(currentVersion)
                runOnUiThread {
                    if (update != null) {
                        showUpdateDialog(update)
                    } else if (manual) {
                        android.app.AlertDialog.Builder(this)
                            .setTitle("Atualização")
                            .setMessage("Última versão já instalada.")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            } catch (_: Exception) {
                // A consulta de atualização não pode impedir o uso normal do aplicativo.
                if (manual) runOnUiThread {
                    android.app.AlertDialog.Builder(this)
                        .setTitle("Atualização")
                        .setMessage("Não foi possível verificar atualizações agora.")
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
        }
    }

    private fun showUpdateDialog(update: HubApi.UpdateInfo) {
        if (isFinishing || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed)) return
        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("Atualização disponível")
            .setMessage("Uma nova atualização está disponível.\n\nDeseja atualizar agora ou mais tarde?")
            .setPositiveButton(if (update.downloadUrl != null) "Atualizar agora" else "Entendi") { _, _ ->
                update.downloadUrl?.let { startUpdateDownload(it) }
            }
        if (!update.force) dialog.setNegativeButton("Mais tarde", null)
        dialog.show()
    }

    private fun startUpdateDownload(url: String) {
        showDownloadScreen("ISL Hub")
        if (hasInstallPermission()) {
            startDownload("ISL Hub", url)
        } else {
            pendingDownloadAppName = "ISL Hub"
            pendingDownloadUrl = url
            downloadTitle.text = "Autorização necessária"
            downloadDescription.text = "Autorize o ISL Hub a instalar a atualização para continuar."
            try { openInstallSettings() } catch (_: Exception) {
                downloadDescription.text = "Abra as configurações do Android e autorize o ISL Hub."
            }
        }
    }

    private fun beginValidation(characters: String) {
        if (validationInProgress) return
        validationInProgress = true
        val code = formatToken(characters)
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(codeInput.windowToken, 0)
        validateButton.isEnabled = false
        status.setTextColor(0xFFDCE7FA.toInt())
        status.text = "Validando seu token com segurança…"
        executor.execute {
            try {
                val preferences = getSharedPreferences("isl_hub", MODE_PRIVATE)
                val installId = preferences.getString("install_id", null) ?: UUID.randomUUID().toString().also {
                    preferences.edit().putString("install_id", it).apply()
                }
                val deviceName = "${Build.MANUFACTURER} ${Build.DEVICE}".trim().take(120)
                val result = HubApi.activate(code, installId, deviceName, Build.MODEL.orEmpty(), Build.VERSION.RELEASE.orEmpty())
                runOnUiThread {
                    activationToken = result.token
                    activeApps = result.apps
                    showSelectionScreen()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = e.message ?: "Não foi possível validar o token. Verifique a conexão e tente novamente."
                    status.setTextColor(0xFFFFA69A.toInt())
                }
            } finally {
                runOnUiThread { validationInProgress = false; validateButton.isEnabled = true }
            }
        }
    }

    private fun showSelectionScreen() {
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        scroll.addView(content, FrameLayout.LayoutParams(-1, -2))
        val panelContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        panelContent.addView(TextView(this).apply {
            text = "ESCOLHA SEU APLICATIVO"
            textSize = 22f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif", Typeface.BOLD); gravity = Gravity.CENTER
        }, matchWrap())
        panelContent.addView(TextView(this).apply {
            text = "SEM MENSALIDADE"
            textSize = 14f
            setTextColor(0xFF8BE6B0.toInt())
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
            setPadding(0, dp(2), 0, dp(2))
        }, matchWrap())
        panelContent.addView(TextView(this).apply {
            text = "Selecione apenas um. Esta escolha não poderá ser alterada."
            textSize = 13f; setTextColor(0xFFC5D0E5.toInt()); gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, dp(10))
        }, matchWrap())
        appsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        activeApps.sortedBy { it.name.trim().lowercase(java.util.Locale.getDefault()) }.forEach { app ->
            appsContainer.addView(appChoice(app), LinearLayout.LayoutParams(-1, dp(154)).apply {
                topMargin = dp(7)
                bottomMargin = dp(7)
            })
        }
        panelContent.addView(appsContainer, matchWrap())
        content.addView(panel(panelContent), LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6); bottomMargin = dp(6)
        })
        screenHost.removeAllViews()
        screenHost.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        appsContainer.getChildAt(0)?.requestFocus()
    }

    private fun appChoice(app: HubApi.HubApp): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = rounded(0xFF13233A.toInt(), 14, 0xFF34527F.toInt(), 1)
        }
        val appKey = "${app.id} ${app.name}".lowercase().filter { it.isLetterOrDigit() }
        val iconId = when {
            appKey.contains("islprime") -> R.drawable.app_islprime_plus
            appKey.contains("newone") || appKey.contains("onep2p") -> R.drawable.app_newone
            appKey.contains("everycine") -> R.drawable.app_everycine
            appKey.contains("veloplay") || appKey.contains("velo") -> R.drawable.app_veloplay
            appKey.contains("saimo") -> R.drawable.app_saimotv
            appKey.contains("stvesportes") || appKey.contains("stvsports") || appKey.contains("stvsport") -> R.drawable.app_stv_esportes
            else -> R.drawable.isl_hub_logo
        }
        val icon = ImageView(this).apply {
            setImageResource(iconId)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Logo de ${app.name}"
        }
        val appInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        appInfo.addView(icon, LinearLayout.LayoutParams(dp(58), dp(58)))
        appInfo.addView(TextView(this).apply {
            text = app.name
            textSize = 14f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(dp(96), dp(28)))
        card.addView(appInfo, LinearLayout.LayoutParams(dp(104), -1))

        val platformButtons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        platformButtons.addView(platformOption(
            iconRes = R.drawable.platform_phone_ref,
            label = "Celular",
            selectedColor = 0xFFFFC107.toInt()
        ) { confirmSelection(app, "Celular", mobileUrlFor(app)) }, LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(5) })
        platformButtons.addView(platformOption(
            iconRes = R.drawable.platform_tv_ref,
            label = "Smart TV/BOX",
            selectedColor = 0xFFFFC107.toInt()
        ) { confirmSelection(app, "Smart TV/BOX", null) }, LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(5) })
        card.addView(platformButtons, LinearLayout.LayoutParams(0, -1, 1f))
        return card
    }

    private fun platformOption(iconRes: Int, label: String, selectedColor: Int, onClick: () -> Unit): View {
        val option = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = label
        }
        // Reserve a mesma altura para os dois desenhos para que os botões
        // tenham exatamente a mesma linha de base. A TV continua visualmente
        // menor dentro desse espaço, com padding interno.
        val isTvIcon = iconRes == R.drawable.platform_tv_ref
        if (isTvIcon) icon.setPadding(0, dp(4), 0, dp(4))
        option.addView(icon, LinearLayout.LayoutParams(-1, dp(56)).apply {
            bottomMargin = dp(4)
        })
        val button = Button(this).apply {
            text = label
            textSize = 10f
            isAllCaps = false
            setTextColor(Color.BLACK)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            background = rounded(Color.WHITE, 22)
            minHeight = 0
            minimumHeight = 0
            setPadding(dp(3), 0, dp(3), 0)
            stateListAnimator = null
            setOnFocusChangeListener { view, focused ->
                view.background = rounded(if (focused) selectedColor else Color.WHITE, 22)
            }
            setOnClickListener { onClick() }
        }
        option.addView(button, LinearLayout.LayoutParams(-1, dp(38)))
        return option
    }

    private fun mobileUrlFor(app: HubApi.HubApp): String? = when (app.id.lowercase()) {
        "everycine" -> everycineMobileUrl
        "veloplay" -> veloplayMobileUrl
        else -> null
    }

    private fun actionButton(label: String) = Button(this).apply {
        text = label; textSize = 17f; isAllCaps = false; setTextColor(Color.WHITE)
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        background = rounded(0xFF2365C8.toInt(), 14, 0xFF78A8F4.toInt(), 1)
        minHeight = dp(54); minimumHeight = dp(54); stateListAnimator = null
        setOnFocusChangeListener { view, focused -> view.background = rounded(if (focused) 0xFF357CE7.toInt() else 0xFF2365C8.toInt(), 14, if (focused) Color.WHITE else 0xFF78A8F4.toInt(), if (focused) 2 else 1) }
    }

    private fun confirmSelection(app: HubApi.HubApp, platform: String, overrideUrl: String?) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Confirmar escolha")
            .setMessage("Escolher ${app.name} para $platform? O servidor registrará a escolha e este token não poderá ser usado para selecionar outro aplicativo.")
            .setNegativeButton("Voltar", null)
            .setPositiveButton("Confirmar") { _, _ -> submitSelection(app, overrideUrl) }
            .show()
    }

    private fun submitSelection(app: HubApi.HubApp, overrideUrl: String?) {
        val token = activationToken ?: run { showErrorScreen("A sessão expirou. Valide outro token."); return }
        for (i in 0 until appsContainer.childCount) appsContainer.getChildAt(i).isEnabled = false
        executor.execute {
            try {
                val chosen = HubApi.selectApp(token, app.id)
                runOnUiThread {
                    activationToken = null
                    val selectedUrl = overrideUrl ?: chosen.downloadUrl
                    showDownloadScreen(chosen.name)
                    if (hasInstallPermission()) {
                        startDownload(chosen.name, selectedUrl)
                    } else {
                        pendingDownloadAppName = chosen.name
                        pendingDownloadUrl = selectedUrl
                        downloadTitle.text = "Autorização necessária"
                        downloadDescription.text = "Autorize o ISL Hub a instalar aplicativos desconhecidos para continuar."
                        try { openInstallSettings() } catch (_: Exception) {
                            downloadDescription.text = "Abra as configurações do Android e autorize o ISL Hub."
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    activationToken = null
                    showErrorScreen(e.message ?: "Não foi possível registrar a escolha. Se a resposta se perdeu, consulte o administrador antes de tentar outro token.")
                }
            }
        }
    }

    private fun showDownloadScreen(appName: String) {
        downloadCompleted = false
        downloadTotalBytes = -1L
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val panelContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        panelContent.addView(TextView(this).apply {
            text = appName; textSize = 25f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif", Typeface.BOLD); gravity = Gravity.CENTER
        }, matchWrap())
        downloadTitle = TextView(this).apply {
            text = "Preparando download…"; textSize = 15f; setTextColor(0xFFC5D0E5.toInt()); gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(15))
        }
        panelContent.addView(downloadTitle, matchWrap())
        downloadProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0; isIndeterminate = true
            progressTintList = android.content.res.ColorStateList.valueOf(0xFF54A0FF.toInt())
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(0xFF43536B.toInt())
        }
        panelContent.addView(downloadProgress, LinearLayout.LayoutParams(-1, dp(14)))
        downloadPercent = TextView(this).apply {
            text = "Conectando…"; textSize = 25f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER; setPadding(0, dp(11), 0, dp(2))
        }
        panelContent.addView(downloadPercent, matchWrap())
        downloadDescription = TextView(this).apply {
            text = ""; textSize = 13f; setTextColor(0xFFC5D0E5.toInt()); gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        panelContent.addView(downloadDescription, matchWrap())
        content.addView(panel(panelContent), LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER })
        screenHost.removeAllViews()
        screenHost.addView(content, FrameLayout.LayoutParams(-1, -1))
    }

    private fun showErrorScreen(message: String) {
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        content.addView(TextView(this).apply {
            text = message; textSize = 17f; setTextColor(0xFFFFB6A6.toInt()); gravity = Gravity.CENTER; setPadding(dp(24), dp(18), dp(24), dp(18))
        }, matchWrap())
        val back = actionButton("Voltar ao início")
        content.addView(back, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(30), dp(12), dp(30), dp(12)) })
        back.setOnClickListener { activationToken = null; activeApps = emptyList(); showTokenScreen() }
        screenHost.removeAllViews()
        screenHost.addView(panel(content), FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        back.requestFocus()
    }

    private fun hasInstallPermission(): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> packageManager.canRequestPackageInstalls()
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> try {
            Settings.Secure.getInt(contentResolver, Settings.Secure.INSTALL_NON_MARKET_APPS, 0) == 1
        } catch (_: Exception) { false }
        else -> true
    }

    private fun openInstallSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
        startActivity(intent)
    }

    private val allowedDownloadHosts = setOf("github.com", "www.github.com", "raw.githubusercontent.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")

    private fun startDownload(appName: String, initialUrl: String) {
        downloadTitle.text = "Baixando seu aplicativo…"
        downloadProgress.isIndeterminate = true
        downloadPercent.text = "Conectando…"
        downloadDescription.text = "O progresso será mostrado aqui."
        executor.execute {
            val partial = File(filesDir, "installer/isl-hub-app.apk.part")
            try {
                val apk = downloadFromServer(initialUrl, partial)
                val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", apk)
                runOnUiThread {
                    downloadCompleted = true
                    downloadProgress.isIndeterminate = false
                    downloadProgress.progress = 100
                    downloadPercent.text = "100%"
                    downloadTitle.text = "Download concluído"
                    downloadDescription.text = "Abrindo a instalação de $appName…"
                    promptInstall(uri)
                }
            } catch (e: Exception) {
                partial.delete()
                runOnUiThread {
                    downloadProgress.isIndeterminate = false
                    downloadTitle.text = "Não foi possível concluir o download"
                    downloadTitle.setTextColor(0xFFFFB6A6.toInt())
                    downloadPercent.text = ""
                    downloadDescription.text = e.message ?: "Verifique a conexão e entre em contato com o administrador."
                }
            }
        }
    }

    private fun downloadFromServer(initialUrl: String, partialFile: File): File {
        var target = Uri.parse(initialUrl)
        var connection: HttpURLConnection? = null
        try {
            for (redirectCount in 0..5) {
                if (target.scheme != "https" || target.host !in allowedDownloadHosts) {
                    throw IllegalStateException("O link retornado pelo servidor não passou na verificação de segurança.")
                }
                connection = (URL(target.toString()).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream")
                    setRequestProperty("User-Agent", "ISLHub-Android")
                }
                connection.connect()
                val response = connection.responseCode
                if (response in 300..399) {
                    val location = connection.getHeaderField("Location") ?: throw IllegalStateException("Redirecionamento de download inválido.")
                    target = Uri.parse(URL(URL(target.toString()), location).toString())
                    connection.disconnect(); connection = null
                    if (redirectCount == 5) throw IllegalStateException("Muitos redirecionamentos durante o download.")
                    continue
                }
                if (response !in 200..299) throw IllegalStateException("O servidor de download respondeu com erro ($response).")
                val total = connection.contentLengthLong
                runOnUiThread {
                    downloadTotalBytes = total
                    downloadProgress.isIndeterminate = total <= 0L
                    downloadPercent.text = if (total > 0) "0%" else "Baixando…"
                    downloadDescription.text = if (total > 0) "0% de ${formatBytes(total)}" else "Recebendo arquivo seguro…"
                }
                partialFile.parentFile?.mkdirs()
                var received = 0L
                var lastUi = 0L
                connection.inputStream.use { input ->
                    FileOutputStream(partialFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            received += count
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (now - lastUi >= 150L || (total > 0 && received >= total)) {
                                lastUi = now
                                val copyBytes = received
                                runOnUiThread {
                                    if (total > 0L) {
                                        val percentage = ((copyBytes * 100L) / total).toInt().coerceIn(0, 99)
                                        downloadProgress.isIndeterminate = false
                                        downloadProgress.progress = percentage
                                        downloadPercent.text = "$percentage%"
                                        downloadDescription.text = "${formatBytes(copyBytes)} de ${formatBytes(total)}"
                                    } else {
                                        downloadPercent.text = formatBytes(copyBytes)
                                        downloadDescription.text = "Baixando aplicativo…"
                                    }
                                }
                            }
                        }
                        output.fd.sync()
                    }
                }
                connection.disconnect(); connection = null
                if (received < 4096L) throw IllegalStateException("O arquivo recebido está incompleto.")
                FileInputStream(partialFile).use { input ->
                    if (input.read() != 0x50 || input.read() != 0x4B) throw IllegalStateException("O arquivo recebido não parece ser um APK válido.")
                }
                val finalFile = File(filesDir, "installer/isl-hub-app.apk")
                finalFile.parentFile?.mkdirs()
                if (finalFile.exists() && !finalFile.delete()) throw IllegalStateException("Não foi possível substituir o instalador anterior.")
                if (!partialFile.renameTo(finalFile)) throw IllegalStateException("Não foi possível finalizar o arquivo baixado.")
                return finalFile
            }
            throw IllegalStateException("Não foi possível obter o arquivo de download.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun formatBytes(value: Long): String {
        if (value < 0) return "—"
        val mb = value / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb) else "${(value / 1024).coerceAtLeast(1)} KB"
    }

    private fun promptInstall(uri: Uri) {
        if (!hasInstallPermission()) {
            pendingInstallUri = uri
            downloadTitle.text = "Permissão necessária"
            downloadDescription.text = "Autorize a instalação nas configurações do Android."
            try { openInstallSettings() }
            catch (_: Exception) { downloadDescription.text = "Abra as configurações do Android e autorize o ISL Hub a instalar apps desconhecidos." }
        } else {
            // O Android continua exigindo a confirmação nativa para instalar.
            launchInstaller(uri)
        }
    }

    private fun launchInstaller(uri: Uri) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (e: Exception) {
            downloadTitle.text = "Não foi possível abrir o instalador"
            downloadDescription.text = e.message ?: "Tente novamente nas configurações do Android."
        }
    }

    override fun onResume() {
        super.onResume()
        val appName = pendingDownloadAppName
        val downloadUrl = pendingDownloadUrl
        if (appName != null && downloadUrl != null) {
            if (hasInstallPermission()) {
                pendingDownloadAppName = null
                pendingDownloadUrl = null
                startDownload(appName, downloadUrl)
            } else if (::downloadDescription.isInitialized) {
                downloadDescription.text = "A autorização ainda não foi ativada. Autorize o ISL Hub para continuar."
            }
        }
        val uri = pendingInstallUri
        if (uri != null && hasInstallPermission()) {
            pendingInstallUri = null
            launchInstaller(uri)
        }
    }
}
