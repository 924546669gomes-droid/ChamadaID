(() => {
  'use strict';
  const A = window.Android;
  const $ = (s) => document.querySelector(s);
  const SAMPLE = 'Maria Silva';

  if (!A) {
    document.body.innerHTML = '<p class="fatal">Esta interface funciona dentro da aplicação Android Chamada ID.</p>';
    return;
  }

  let settings = JSON.parse(A.getSettings());
  let perms = { phone: false, contacts: false };
  let saveTimer, toastTimer;

  /* ---------- utilitários ---------- */
  function toast(msg) {
    const t = $('#toast');
    t.textContent = msg;
    t.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => t.classList.remove('show'), 2800);
  }

  function save() {
    clearTimeout(saveTimer);
    saveTimer = setTimeout(() => {
      if (!A.saveSettings(JSON.stringify(settings))) toast('Não foi possível guardar as definições.');
    }, 250);
  }

  const phrase = () => settings.template.replace('{nome}', SAMPLE);

  /* ---------- Início ---------- */
  function renderHome() {
    const allOk = perms.phone && perms.contacts;
    const hero = $('#heroCard');
    let state, title, sub;
    if (!settings.announceEnabled) {
      state = 'off'; title = 'Anunciador desligado'; sub = 'Ativa o interruptor para anunciar chamadas.';
    } else if (!allOk) {
      state = 'warn'; title = 'Permissões em falta'; sub = 'Concede as permissões para identificar quem liga.';
    } else {
      state = 'ok'; title = 'Configuração pronta'; sub = 'Permissões concedidas e anunciador ativado.';
    }
    hero.dataset.state = state;
    $('#heroTitle').textContent = title;
    $('#heroSub').textContent = sub;
    $('#announceEnabled').checked = settings.announceEnabled;

    setChip('#chipPhone', perms.phone);
    setChip('#chipContacts', perms.contacts);
    $('#permActions').style.display = allOk ? 'none' : 'flex';
    $('#previewText').textContent = phrase();
  }

  function setChip(sel, ok) {
    const c = $(sel);
    c.textContent = ok ? 'Concedida' : 'Em falta';
    c.className = 'chip ' + (ok ? 'ok' : 'no');
  }

  function readPerms() {
    try { perms = JSON.parse(A.getPermissions()); } catch (e) { /* mantém estado */ }
    renderHome();
  }
  window.onPermissionsChanged = readPerms;

  /* ---------- Voz ---------- */
  function speak(hintSel) {
    const r = A.testVoice(phrase(), JSON.stringify(settings));
    const hint = hintSel ? $(hintSel) : null;
    const msgs = {
      ok: '',
      not_ready: 'O motor de voz ainda está a iniciar. Tenta de novo.',
      lang_missing: 'Falta o pacote de voz em português. Instala-o em Definições do Android › Texto para voz.',
      error: 'Não foi possível reproduzir a voz.'
    };
    const m = msgs[r] ?? msgs.error;
    if (hint) hint.textContent = m;
    if (m) toast(m);
  }

  function loadVoices(retries = 6) {
    let r;
    try { r = JSON.parse(A.getVoices(settings.language)); } catch (e) { return; }
    if (!r.ready && retries > 0) { setTimeout(() => loadVoices(retries - 1), 600); return; }
    const sel = $('#voice');
    sel.innerHTML = '';
    sel.add(new Option('Voz predefinida do sistema', ''));
    r.voices.forEach((v) => sel.add(new Option(v.label, v.name)));
    sel.value = settings.voiceName;
    if (sel.value !== settings.voiceName) { settings.voiceName = ''; sel.value = ''; }
    $('#voiceHint').textContent = r.ready && r.voices.length === 0
      ? 'Sem vozes neste idioma. Instala-as em Definições do Android › Texto para voz.' : '';
  }

  /* ---------- Definições ---------- */
  function renderSettings() {
    $('#announceUnknown').checked = settings.announceUnknown;
    $('#template').value = settings.template;
    $('#language').value = settings.language;
    $('#volume').value = settings.volume;
    $('#speed').value = settings.speed;
    $('#volumeOut').textContent = settings.volume + '%';
    $('#speedOut').textContent = (settings.speed / 100).toFixed(1) + '×';
  }

  /* ---------- eventos ---------- */
  $('#announceEnabled').addEventListener('change', (e) => {
    settings.announceEnabled = e.target.checked; renderHome(); save();
  });
  $('#announceUnknown').addEventListener('change', (e) => {
    settings.announceUnknown = e.target.checked; save();
  });
  $('#template').addEventListener('input', (e) => {
    const v = e.target.value.trim();
    const valid = v.includes('{nome}');
    e.target.classList.toggle('bad', !valid);
    $('#templateHint').textContent = valid ? 'Usa {nome} onde o nome deve ser dito.' : 'A frase tem de conter {nome}.';
    if (valid) { settings.template = v; renderHome(); save(); }
  });
  $('#language').addEventListener('change', (e) => {
    settings.language = e.target.value; settings.voiceName = ''; loadVoices(); save();
  });
  $('#voice').addEventListener('change', (e) => { settings.voiceName = e.target.value; save(); });
  $('#volume').addEventListener('input', (e) => {
    settings.volume = +e.target.value; $('#volumeOut').textContent = settings.volume + '%'; save();
  });
  $('#speed').addEventListener('input', (e) => {
    settings.speed = +e.target.value; $('#speedOut').textContent = (settings.speed / 100).toFixed(1) + '×'; save();
  });
  $('#btnTest').addEventListener('click', () => speak('#voiceHint'));
  $('#btnPreview').addEventListener('click', () => speak('#previewHint'));
  $('#btnGrant').addEventListener('click', () => A.requestPermissions());
  $('#btnSystem').addEventListener('click', () => A.openAppSettings());

  document.querySelectorAll('.tab').forEach((tab) => tab.addEventListener('click', () => {
    document.querySelectorAll('.tab').forEach((t) => t.classList.toggle('active', t === tab));
    document.querySelectorAll('.view').forEach((v) => v.classList.toggle('active', v.id === 'view-' + tab.dataset.view));
    $('main').scrollTop = 0;
  }));

  /* ---------- arranque ---------- */
  renderSettings();
  readPerms();
  loadVoices();
})();
