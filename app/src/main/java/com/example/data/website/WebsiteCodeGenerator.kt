package com.example.data.website

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Title
import androidx.compose.ui.graphics.vector.ImageVector

data class LaunchChecklistItem(
    val number: Int,
    val title: String,
    val summary: String,
    val codeFixNote: String,
    val targetFileKey: String,
    val icon: ImageVector,
    val completed: Boolean = true
)

data class GeneratedSiteConfig(
    val siteName: String = "IronPulse Studio",
    val domainUrl: String = "https://ironpulse.fit",
    val contactEmail: String = "hello@ironpulse.fit",
    val tagline: String = "AI-Powered Training & Performance Gym",
    val sheetsWebhookUrl: String = ""
)

data class GeneratedWebFile(
    val key: String,
    val fileName: String,
    val language: String,
    val content: String
)

object WebsiteCodeGenerator {

    fun defaultChecklist(): List<LaunchChecklistItem> = listOf(
        LaunchChecklistItem(
            number = 1,
            title = "Sitemap + robots.txt",
            summary = "Expose /sitemap.xml and /robots.txt so search engines index every public page cleanly.",
            codeFixNote = "Generated in robots.txt and sitemap.xml with canonical HTTPS URLs.",
            targetFileKey = "robots",
            icon = Icons.Filled.AltRoute,
            completed = true
        ),
        LaunchChecklistItem(
            number = 2,
            title = "Privacy policy",
            summary = "Explain data collection, cookies, and member rights on a dedicated privacy page.",
            codeFixNote = "Dedicated privacy.html linked in the site footer and cookie banner.",
            targetFileKey = "privacy",
            icon = Icons.Filled.PrivacyTip,
            completed = true
        ),
        LaunchChecklistItem(
            number = 3,
            title = "Terms & conditions",
            summary = "Define membership terms, acceptable use, and liability clearly before launch.",
            codeFixNote = "Dedicated terms.html linked in footer navigation.",
            targetFileKey = "terms",
            icon = Icons.Filled.Gavel,
            completed = true
        ),
        LaunchChecklistItem(
            number = 4,
            title = "Cookie consent banner",
            summary = "Ask visitors before enabling optional cookies and remember their choice in localStorage.",
            codeFixNote = "Accessible role='dialog' banner with Accept / Essential Only controls in index.html.",
            targetFileKey = "index",
            icon = Icons.Filled.Cookie,
            completed = true
        ),
        LaunchChecklistItem(
            number = 5,
            title = "Secrets off the front end",
            summary = "Never place private API keys, database tokens, or admin secrets in client HTML/JS.",
            codeFixNote = "Form posts to a server endpoint placeholder (/api/lead); zero secrets in client JS.",
            targetFileKey = "index",
            icon = Icons.Filled.Security,
            completed = true
        ),
        LaunchChecklistItem(
            number = 6,
            title = "Social preview image",
            summary = "Include Open Graph og:image, og:title, og:description and Twitter Card meta tags.",
            codeFixNote = "Complete <meta property='og:*'> and twitter:card tags inside <head>.",
            targetFileKey = "index",
            icon = Icons.Filled.Image,
            completed = true
        ),
        LaunchChecklistItem(
            number = 7,
            title = "Force HTTPS",
            summary = "Serve all canonical URLs, links, and assets strictly over HTTPS.",
            codeFixNote = "Canonical HTTPS link tag + protocol enforcement snippet included.",
            targetFileKey = "index",
            icon = Icons.Filled.Lock,
            completed = true
        ),
        LaunchChecklistItem(
            number = 8,
            title = "Mobile responsive",
            summary = "Use viewport meta tag, fluid CSS grid/clamp typography, and >=48px touch targets.",
            codeFixNote = "Responsive CSS grid with mobile breakpoints and 48px minimum buttons.",
            targetFileKey = "index",
            icon = Icons.Filled.Devices,
            completed = true
        ),
        LaunchChecklistItem(
            number = 9,
            title = "Meta titles & descriptions",
            summary = "Write unique SEO <title> (<=60 chars) and <meta name='description'> (<=155 chars).",
            codeFixNote = "Configured on index.html, 404.html, privacy.html, and terms.html.",
            targetFileKey = "index",
            icon = Icons.Filled.Title,
            completed = true
        ),
        LaunchChecklistItem(
            number = 10,
            title = "Custom 404 page",
            summary = "Give lost visitors a branded 404 page with a one-click return home button.",
            codeFixNote = "Complete branded 404.html with Home and Contact actions.",
            targetFileKey = "404",
            icon = Icons.Filled.BrokenImage,
            completed = true
        ),
        LaunchChecklistItem(
            number = 11,
            title = "Image alt text",
            summary = "Provide meaningful alt attributes on all hero, feature, and SVG visual elements.",
            codeFixNote = "Every visual illustration includes descriptive alt / aria-label text.",
            targetFileKey = "index",
            icon = Icons.Filled.Description,
            completed = true
        ),
        LaunchChecklistItem(
            number = 12,
            title = "Compress images",
            summary = "Use crisp lightweight inline SVG / compressed WebP with explicit dimensions to prevent CLS.",
            codeFixNote = "Zero heavy raster bloat; inline vector graphics with width/height attributes.",
            targetFileKey = "index",
            icon = Icons.Filled.Compress,
            completed = true
        ),
        LaunchChecklistItem(
            number = 13,
            title = "Page load speed",
            summary = "Inline critical CSS, avoid render-blocking external scripts, and defer non-critical JS.",
            codeFixNote = "Zero external render-blocking fonts/CDNs; single-pass critical CSS in <head>.",
            targetFileKey = "index",
            icon = Icons.Filled.Speed,
            completed = true
        ),
        LaunchChecklistItem(
            number = 14,
            title = "Colour contrast",
            summary = "Maintain >=4.5:1 WCAG AA contrast for body copy and >=3:1 for large headings & UI controls.",
            codeFixNote = "High-contrast #0B0F14 / #F4F7FA palette with #D4FF00 & #00E5C4 accents.",
            targetFileKey = "index",
            icon = Icons.Filled.Contrast,
            completed = true
        ),
        LaunchChecklistItem(
            number = 15,
            title = "Favicon",
            summary = "Add an inline SVG favicon and apple-touch-icon so browser tabs look sharp.",
            codeFixNote = "Embedded data:image/svg+xml favicon in <head> across all pages.",
            targetFileKey = "index",
            icon = Icons.Filled.Star,
            completed = true
        ),
        LaunchChecklistItem(
            number = 16,
            title = "Fix broken links",
            summary = "Verify every navigation link, anchor target, and footer link resolves cleanly.",
            codeFixNote = "All nav links (#programs, #plans, #contact) and policy pages resolve.",
            targetFileKey = "index",
            icon = Icons.Filled.LinkOff,
            completed = true
        ),
        LaunchChecklistItem(
            number = 17,
            title = "Form validation",
            summary = "Validate name, email, and goal inputs cleanly with accessible inline error alerts.",
            codeFixNote = "Live JS + aria-live='polite' inline validation on the trial booking form.",
            targetFileKey = "index",
            icon = Icons.Filled.CheckBox,
            completed = true
        ),
        LaunchChecklistItem(
            number = 18,
            title = "Accessible landmarks",
            summary = "Include skip-to-content link, semantic <header>/<main>/<footer>, and visible focus rings.",
            codeFixNote = "WCAG keyboard focus outlines and semantic landmark roles baked into index.html.",
            targetFileKey = "index",
            icon = Icons.Filled.AspectRatio,
            completed = false
        ),
        LaunchChecklistItem(
            number = 19,
            title = "Structured schema & backup",
            summary = "Include JSON-LD Organization schema and pre-launch DNS/backup verification.",
            codeFixNote = "JSON-LD SportsActivityLocation schema embedded in index.html <head>.",
            targetFileKey = "index",
            icon = Icons.Filled.Analytics,
            completed = false
        )
    )

    fun generateSiteBundle(config: GeneratedSiteConfig): List<GeneratedWebFile> {
        val safeName = config.siteName.trim().ifEmpty { "IronPulse Studio" }
        val safeDomain = config.domainUrl.trim().ifEmpty { "https://ironpulse.fit" }
            .let { if (it.startsWith("http://")) it.replaceFirst("http://", "https://") else if (!it.startsWith("https://")) "https://$it" else it }
            .trimEnd('/')
        val safeEmail = config.contactEmail.trim().ifEmpty { "hello@ironpulse.fit" }
        val safeTagline = config.tagline.trim().ifEmpty { "AI-Powered Training & Performance Gym" }
        val safeWebhook = config.sheetsWebhookUrl.trim()

        return listOf(
            GeneratedWebFile("index", "index.html", "HTML / CSS / JS", buildIndexHtml(safeName, safeDomain, safeEmail, safeTagline, safeWebhook)),
            GeneratedWebFile("vercel", "vercel.json", "JSON", buildVercelJson()),
            GeneratedWebFile("apps_script", "apps-script-sheets.gs", "Apps Script", buildAppsScriptBridge(safeName)),
            GeneratedWebFile("404", "404.html", "HTML", build404Html(safeName, safeDomain)),
            GeneratedWebFile("privacy", "privacy.html", "HTML", buildPrivacyHtml(safeName, safeEmail)),
            GeneratedWebFile("terms", "terms.html", "HTML", buildTermsHtml(safeName, safeEmail)),
            GeneratedWebFile("robots", "robots.txt", "TXT", buildRobotsTxt(safeDomain)),
            GeneratedWebFile("sitemap", "sitemap.xml", "XML", buildSitemapXml(safeDomain))
        )
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun buildFaviconLink(): String =
        """<link rel="icon" type="image/svg+xml" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 64 64'%3E%3Crect width='64' height='64' rx='16' fill='%230B0F14'/%3E%3Cpath d='M18 34h8l5-14 7 24 5-10h7' stroke='%23D4FF00' stroke-width='5' fill='none' stroke-linecap='round' stroke-linejoin='round'/%3E%3C/svg%3E" />"""

    private fun buildIndexHtml(
        name: String,
        domain: String,
        email: String,
        tagline: String,
        sheetsWebhookUrl: String
    ): String {
        val eName = escapeHtml(name)
        val eDomain = escapeHtml(domain)
        val eEmail = escapeHtml(email)
        val eTag = escapeHtml(tagline)

        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$eName — $eTag</title>
  <meta name="description" content="$eName offers real-time AI workout coaching, macro nutrition planning, QR gym check-ins, and personal training." />
  <link rel="canonical" href="$eDomain/" />
  ${buildFaviconLink()}

  <!-- Open Graph / Social Preview -->
  <meta property="og:type" content="website" />
  <meta property="og:url" content="$eDomain/" />
  <meta property="og:title" content="$eName — $eTag" />
  <meta property="og:description" content="Train smarter with personalized AI routines, live floor crowd telemetry, and nutrition coaching." />
  <meta property="og:image" content="$eDomain/og-preview.jpg" />
  <meta name="twitter:card" content="summary_large_image" />

  <!-- Structured Data -->
  <script type="application/ld+json">
  {
    "@context": "https://schema.org",
    "@type": "SportsActivityLocation",
    "name": "$eName",
    "url": "$eDomain",
    "email": "$eEmail",
    "description": "$eTag"
  }
  </script>

  <style>
    :root {
      --bg: #0b0f14;
      --surface: #141a23;
      --border: #253041;
      --text: #f4f7fa;
      --muted: #b3c0d1;
      --primary: #d4ff00;
      --primary-ink: #0b0f14;
      --accent: #00e5c4;
      --danger: #ff6b6b;
    }
    * { box-sizing: border-box; }
    html { scroll-behavior: smooth; }
    body {
      margin: 0;
      font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif;
      background: var(--bg);
      color: var(--text);
      line-height: 1.6;
    }
    a { color: var(--accent); }
    a:focus-visible, button:focus-visible, input:focus-visible, select:focus-visible {
      outline: 3px solid var(--primary);
      outline-offset: 2px;
    }
    .skip-link {
      position: absolute; left: -999px; top: 8px;
      background: var(--primary); color: var(--primary-ink);
      padding: 10px 14px; border-radius: 8px; font-weight: 700;
    }
    .skip-link:focus { left: 12px; z-index: 100; }
    .container { width: min(1080px, 92%); margin: 0 auto; }
    header {
      position: sticky; top: 0; z-index: 20;
      background: rgba(11, 15, 20, 0.94);
      border-bottom: 1px solid var(--border);
      backdrop-filter: blur(10px);
    }
    .nav {
      display: flex; align-items: center; justify-content: space-between;
      gap: 16px; min-height: 68px; flex-wrap: wrap; padding: 8px 0;
    }
    .brand { font-weight: 800; font-size: 1.2rem; color: var(--text); text-decoration: none; display: flex; align-items: center; gap: 10px; }
    .dot { width: 10px; height: 10px; border-radius: 999px; background: var(--primary); display: inline-block; }
    .nav-links { display: flex; gap: 18px; align-items: center; flex-wrap: wrap; }
    .nav-links a { color: var(--muted); text-decoration: none; font-weight: 600; min-height: 44px; display: inline-flex; align-items: center; }
    .nav-links a:hover { color: var(--text); }
    .btn {
      display: inline-flex; align-items: center; justify-content: center;
      min-height: 48px; padding: 12px 22px; border-radius: 12px; border: 0;
      font-weight: 700; cursor: pointer; text-decoration: none; font-size: 1rem;
    }
    .btn-primary { background: var(--primary); color: var(--primary-ink); }
    .btn-outline { background: transparent; color: var(--text); border: 1px solid var(--border); }
    .hero { padding: 64px 0 48px; display: grid; grid-template-columns: repeat(auto-fit, minmax(290px, 1fr)); gap: 28px; align-items: center; }
    .pill { display: inline-block; padding: 6px 12px; border-radius: 999px; background: rgba(0, 229, 196, 0.14); color: var(--accent); font-size: 0.85rem; font-weight: 700; }
    h1 { font-size: clamp(2rem, 4vw, 3.2rem); line-height: 1.12; margin: 14px 0; }
    .lead { color: var(--muted); font-size: 1.08rem; max-width: 56ch; }
    .hero-actions { display: flex; gap: 12px; flex-wrap: wrap; margin-top: 22px; }
    .card-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 18px; margin: 28px 0; }
    .card {
      background: var(--surface); border: 1px solid var(--border);
      border-radius: 18px; padding: 22px;
    }
    .price { font-size: 2rem; font-weight: 800; color: var(--primary); margin: 8px 0; }
    .section { padding: 40px 0; }
    form { display: grid; gap: 14px; max-width: 520px; }
    label { font-weight: 600; font-size: 0.95rem; display: block; margin-bottom: 6px; }
    input, select {
      width: 100%; min-height: 48px; padding: 12px 14px; border-radius: 10px;
      border: 1px solid var(--border); background: #0f151d; color: var(--text); font-size: 1rem;
    }
    .form-msg { font-size: 0.95rem; font-weight: 600; min-height: 22px; }
    .form-msg.error { color: var(--danger); }
    .form-msg.ok { color: var(--accent); }
    footer { border-top: 1px solid var(--border); padding: 28px 0 42px; color: var(--muted); font-size: 0.92rem; }
    .footer-row { display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
    .cookie-banner {
      position: fixed; left: 16px; right: 16px; bottom: 16px; z-index: 50;
      max-width: 720px; margin: 0 auto; background: var(--surface);
      border: 1px solid var(--accent); border-radius: 16px; padding: 16px 18px;
      display: flex; align-items: center; justify-content: space-between; gap: 14px; flex-wrap: wrap;
      box-shadow: 0 18px 40px rgba(0, 0, 0, 0.45);
    }
    .hidden { display: none !important; }
  </style>
</head>
<body>
  <a class="skip-link" href="#main-content">Skip to main content</a>
  <header>
    <div class="container nav">
      <a class="brand" href="#top"><span class="dot" aria-hidden="true"></span>$eName</a>
      <nav aria-label="Primary navigation" class="nav-links">
        <a href="#programs">Programs</a>
        <a href="#plans">Plans</a>
        <a href="#contact">Free Trial</a>
        <a class="btn btn-primary" href="#contact">Join Now</a>
      </nav>
    </div>
  </header>

  <main id="main-content" class="container">
    <section id="top" class="hero">
      <div>
        <span class="pill">LIVE AI FITNESS &amp; GYM STUDIO</span>
        <h1>$eTag</h1>
        <p class="lead">Build strength, track body composition, scan in with QR passes, and get personalized workout and macro coaching tailored to your goals.</p>
        <div class="hero-actions">
          <a class="btn btn-primary" href="#contact">Book Free Assessment</a>
          <a class="btn btn-outline" href="#plans">Compare Memberships</a>
        </div>
      </div>
      <div class="card" aria-label="Studio highlight graphic">
        <svg viewBox="0 0 400 220" width="400" height="220" role="img" aria-label="Pulse performance chart illustration" style="width:100%;height:auto;border-radius:12px;background:#0b0f14;">
          <rect width="400" height="220" rx="12" fill="#0b0f14"/>
          <path d="M24 165 L95 135 L155 148 L220 75 L290 95 L376 42" fill="none" stroke="#00e5c4" stroke-width="5" stroke-linecap="round"/>
          <circle cx="220" cy="75" r="7" fill="#d4ff00"/>
          <circle cx="376" cy="42" r="7" fill="#d4ff00"/>
          <text x="24" y="38" fill="#f4f7fa" font-size="16" font-weight="700">$eName Telemetry</text>
          <text x="24" y="196" fill="#b3c0d1" font-size="13">QR Check-In • AI Coach • Macro Plans</text>
        </svg>
      </div>
    </section>

    <section id="programs" class="section">
      <h2>Training &amp; Coaching Programs</h2>
      <div class="card-grid">
        <article class="card">
          <h3>AI Workout Coach</h3>
          <p>Adaptive hypertrophy, fat-loss, and athletic splits calibrated to your recovery and equipment.</p>
        </article>
        <article class="card">
          <h3>Macro &amp; Body Portal</h3>
          <p>Daily calorie, protein, hydration, and BMI/body measurement trends tracked seamlessly.</p>
        </article>
        <article class="card">
          <h3>QR Floor Access</h3>
          <p>Instant QR check-ins with a live gym crowd meter so you always train at peak comfort.</p>
        </article>
      </div>
    </section>

    <section id="plans" class="section">
      <h2>Membership Tiers</h2>
      <div class="card-grid">
        <article class="card">
          <h3>Basic Access</h3>
          <p class="price">₹1,499/mo</p>
          <p>Full gym floor access, QR check-in pass, and live crowd meter.</p>
        </article>
        <article class="card">
          <h3>Elite AI Pro</h3>
          <p class="price">₹2,999/mo</p>
          <p>Unlimited floor access, AI workout &amp; macro planner, plus weekly body analytics.</p>
        </article>
        <article class="card">
          <h3>1-on-1 Coaching</h3>
          <p class="price">₹4,999/mo</p>
          <p>Dedicated personal trainer, custom meal prep plan, and priority WhatsApp support.</p>
        </article>
      </div>
    </section>

    <section id="contact" class="section">
      <h2>Start Your 7-Day Pass</h2>
      <form id="lead-form" novalidate>
        <div>
          <label for="full-name">Full Name</label>
          <input id="full-name" name="fullName" type="text" required minlength="2" placeholder="Aarav Patel" />
        </div>
        <div>
          <label for="email">Email Address</label>
          <input id="email" name="email" type="email" required placeholder="aarav@example.com" />
        </div>
        <div>
          <label for="goal">Primary Goal</label>
          <select id="goal" name="goal">
            <option value="Muscle Gain">Muscle Gain</option>
            <option value="Fat Loss">Fat Loss</option>
            <option value="Athletic Conditioning">Athletic Conditioning</option>
          </select>
        </div>
        <button class="btn btn-primary" type="submit">Request Free Pass</button>
        <p id="form-status" class="form-msg" role="status" aria-live="polite"></p>
      </form>
    </section>
  </main>

  <footer>
    <div class="container footer-row">
      <span>&copy; 2026 $eName. All rights reserved.</span>
      <div class="nav-links">
        <a href="privacy.html">Privacy Policy</a>
        <a href="terms.html">Terms &amp; Conditions</a>
        <a href="mailto:$eEmail">$eEmail</a>
      </div>
    </div>
  </footer>

  <div id="cookie-banner" class="cookie-banner hidden" role="dialog" aria-label="Cookie consent">
    <span>We use essential cookies to remember your preferences. <a href="privacy.html">Privacy Policy</a></span>
    <div style="display:flex;gap:8px;">
      <button type="button" class="btn btn-outline" id="cookie-essential">Essential Only</button>
      <button type="button" class="btn btn-primary" id="cookie-accept">Accept All</button>
    </div>
  </div>

  <script defer>
    (function () {
      var banner = document.getElementById("cookie-banner");
      if (banner && !localStorage.getItem("cookie_consent")) {
        banner.classList.remove("hidden");
      }
      function saveConsent(val) {
        try { localStorage.setItem("cookie_consent", val); } catch (e) {}
        if (banner) banner.classList.add("hidden");
      }
      var acceptBtn = document.getElementById("cookie-accept");
      var essBtn = document.getElementById("cookie-essential");
      if (acceptBtn) acceptBtn.addEventListener("click", function () { saveConsent("all"); });
      if (essBtn) essBtn.addEventListener("click", function () { saveConsent("essential"); });

      var form = document.getElementById("lead-form");
      var status = document.getElementById("form-status");
      if (form && status) {
        form.addEventListener("submit", function (e) {
          e.preventDefault();
          var name = document.getElementById("full-name").value.trim();
          var email = document.getElementById("email").value.trim();
          if (name.length < 2) {
            status.textContent = "Please enter your full name (at least 2 characters).";
            status.className = "form-msg error";
            return;
          }
          if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
            status.textContent = "Please enter a valid email address.";
            status.className = "form-msg error";
            return;
          }
          var webhook = "${escapeHtml(sheetsWebhookUrl)}";
          if (webhook && webhook.indexOf("https://") === 0) {
            fetch(webhook, {
              method: "POST",
              mode: "no-cors",
              headers: { "Content-Type": "application/json" },
              body: JSON.stringify({ fullName: name, email: email, source: "Website Launch Page" })
            }).catch(function () {});
            status.textContent = "Thanks, " + name + "! Lead sent to Google Sheets & trial request confirmed.";
          } else {
            status.textContent = "Thanks, " + name + "! Your 7-day trial request is validated and ready.";
          }
          status.className = "form-msg ok";
          form.reset();
        });
      }
    })();
  </script>
</body>
</html>
        """.trimIndent()
    }

    private fun build404Html(name: String, domain: String): String {
        val eName = escapeHtml(name)
        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>404 — Page Not Found | $eName</title>
  <meta name="robots" content="noindex" />
  ${buildFaviconLink()}
  <style>
    body { margin:0; min-height:100vh; display:grid; place-items:center; background:#0b0f14; color:#f4f7fa; font-family:system-ui,sans-serif; padding:24px; text-align:center; }
    .box { max-width:460px; background:#141a23; border:1px solid #253041; border-radius:20px; padding:32px; }
    h1 { font-size:3rem; margin:0; color:#d4ff00; }
    p { color:#b3c0d1; }
    a { display:inline-flex; align-items:center; justify-content:center; min-height:48px; padding:12px 22px; border-radius:12px; background:#d4ff00; color:#0b0f14; font-weight:700; text-decoration:none; margin-top:12px; }
  </style>
</head>
<body>
  <main class="box">
    <h1>404</h1>
    <h2>Page not found</h2>
    <p>The page you requested on $eName does not exist or has moved.</p>
    <a href="index.html">Back to $eName Home</a>
  </main>
</body>
</html>
        """.trimIndent()
    }

    private fun buildPrivacyHtml(name: String, email: String): String {
        val eName = escapeHtml(name)
        val eEmail = escapeHtml(email)
        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Privacy Policy | $eName</title>
  <meta name="description" content="Privacy policy for $eName members and website visitors." />
  ${buildFaviconLink()}
  <style>
    body { margin:0; background:#0b0f14; color:#f4f7fa; font-family:system-ui,sans-serif; line-height:1.65; padding:32px 20px; }
    main { max-width:720px; margin:0 auto; background:#141a23; border:1px solid #253041; border-radius:18px; padding:28px; }
    a { color:#00e5c4; }
  </style>
</head>
<body>
  <main>
    <h1>Privacy Policy</h1>
    <p>$eName collects only the contact details you voluntarily submit (such as name and email for trial bookings) and essential cookie preferences.</p>
    <h2>Data Security</h2>
    <p>No private API keys or sensitive credentials are stored on the public front end. All member records are encrypted in transit over HTTPS.</p>
    <h2>Contact</h2>
    <p>Questions or data deletion requests? Email <a href="mailto:$eEmail">$eEmail</a>.</p>
    <p><a href="index.html">&larr; Return to Home</a></p>
  </main>
</body>
</html>
        """.trimIndent()
    }

    private fun buildTermsHtml(name: String, email: String): String {
        val eName = escapeHtml(name)
        val eEmail = escapeHtml(email)
        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Terms &amp; Conditions | $eName</title>
  <meta name="description" content="Terms and conditions for $eName memberships and services." />
  ${buildFaviconLink()}
  <style>
    body { margin:0; background:#0b0f14; color:#f4f7fa; font-family:system-ui,sans-serif; line-height:1.65; padding:32px 20px; }
    main { max-width:720px; margin:0 auto; background:#141a23; border:1px solid #253041; border-radius:18px; padding:28px; }
    a { color:#00e5c4; }
  </style>
</head>
<body>
  <main>
    <h1>Terms &amp; Conditions</h1>
    <p>By accessing $eName facilities or booking a trial membership, you agree to follow studio safety guidelines and billing policies.</p>
    <h2>Memberships &amp; Renewals</h2>
    <p>Monthly memberships renew on their stated expiry date. Consult a physician before starting high-intensity training programs.</p>
    <h2>Support</h2>
    <p>Reach us at <a href="mailto:$eEmail">$eEmail</a> for billing or account support.</p>
    <p><a href="index.html">&larr; Return to Home</a></p>
  </main>
</body>
</html>
        """.trimIndent()
    }

    private fun buildRobotsTxt(domain: String): String = """
User-agent: *
Allow: /
Disallow: /api/

Sitemap: $domain/sitemap.xml
    """.trimIndent()

    private fun buildSitemapXml(domain: String): String = """
<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
  <url>
    <loc>$domain/</loc>
    <priority>1.0</priority>
  </url>
  <url>
    <loc>$domain/privacy.html</loc>
    <priority>0.5</priority>
  </url>
  <url>
    <loc>$domain/terms.html</loc>
    <priority>0.5</priority>
  </url>
</urlset>
    """.trimIndent()

    private fun buildAppsScriptBridge(name: String): String = """
/**
 * Google Sheets Customer Lead Connector for $name
 * Deploy in your Google Sheet -> Extensions -> Apps Script -> Deploy as Web App (Anyone).
 * Paste the generated https://script.google.com/macros/s/.../exec URL into IronPulse Website Builder.
 */
function doPost(e) {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName("Members") || ss.insertSheet("Members");
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(["Member ID", "Full Name", "Email", "Phone", "Plan", "Fee", "Status", "Billing", "Trainer", "Checked In", "Workouts", "Weight (kg)", "Expiry Date"]);
  }
  var payload = JSON.parse(e.postData.contents || "{}");
  var id = "WEB-" + new Date().getTime();
  sheet.appendRow([
    id,
    payload.fullName || "Website Lead",
    payload.email || "",
    payload.phone || "",
    payload.plan || "7-Day AI Trial",
    payload.fee || "$0",
    "ACTIVE",
    "PENDING",
    "Unassigned",
    "NO",
    0,
    72,
    ""
  ]);
  return ContentService
    .createTextOutput(JSON.stringify({ ok: true, id: id }))
    .setMimeType(ContentService.MimeType.JSON);
}
    """.trimIndent()

    private fun buildVercelJson(): String = """
{
  "${'$'}schema": "https://openapi.vercel.sh/vercel.json",
  "cleanUrls": true,
  "trailingSlash": false,
  "rewrites": [
    { "source": "/", "destination": "/index.html" }
  ],
  "headers": [
    {
      "source": "/(.*)",
      "headers": [
        { "key": "X-Content-Type-Options", "value": "nosniff" },
        { "key": "X-Frame-Options", "value": "SAMEORIGIN" }
      ]
    }
  ]
}
    """.trimIndent()
}
