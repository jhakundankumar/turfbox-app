package com.example.data.live

/**
 * Self-contained, 100% offline HTML5 + CSS + JS read-only live cricket scoreboard
 * served directly from the host scorer's Android phone for browsers (Android / iOS)
 * that do not have the TurfBox app installed.
 */
internal object LiveWebScoreboardHtml {
    val HTML: String = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no" />
<title>TurfBox Live Scoreboard</title>
<style>
  :root {
    --bg: #0a110d;
    --surface: #121c16;
    --surface2: #19271f;
    --border: rgba(255,255,255,0.09);
    --text: #f3f7f4;
    --muted: #98aba0;
    --lime: #cefa36;
    --limeInk: #0e1612;
    --coral: #ff5a5f;
    --coralBg: rgba(255,90,95,0.16);
    --sky: #38bdf8;
    --skyBg: rgba(56,189,248,0.16);
    --amber: #f59e0b;
    --amberBg: rgba(245,158,11,0.16);
    --turfBg: rgba(206,250,54,0.12);
  }
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    background: radial-gradient(circle at top center, rgba(206,250,54,0.09), transparent 36%), var(--bg);
    color: var(--text);
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
    min-height: 100vh;
    padding: 14px 14px 36px;
  }
  .wrap { max-width: 560px; margin: 0 auto; display: flex; flex-direction: column; gap: 12px; }
  .topbar {
    display: flex; align-items: center; justify-content: space-between; gap: 10px;
    padding: 4px 2px;
  }
  .brand { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
  .brand-kicker {
    font-size: 10px; font-weight: 800; letter-spacing: 1px; color: var(--muted);
    display: flex; align-items: center; gap: 6px;
  }
  .match-title {
    font-size: 17px; font-weight: 800; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  }
  .pill {
    display: inline-flex; align-items: center; gap: 6px; padding: 5px 11px;
    border-radius: 999px; font-size: 11px; font-weight: 800; letter-spacing: 0.6px;
    border: 1px solid var(--border); background: var(--surface2); color: var(--muted);
    flex-shrink: 0;
  }
  .pill.live { background: var(--coralBg); color: var(--coral); border-color: rgba(255,90,95,0.45); }
  .pill.retry { background: var(--amberBg); color: var(--amber); border-color: rgba(245,158,11,0.45); }
  .dot {
    width: 7px; height: 7px; border-radius: 50%; background: currentColor;
    animation: pulse 1.2s infinite ease-in-out;
  }
  @keyframes pulse { 0%, 100% { opacity: 1; transform: scale(1); } 50% { opacity: 0.35; transform: scale(0.8); } }
  .banner {
    display: none; padding: 10px 13px; border-radius: 14px; font-size: 13px; font-weight: 600;
    background: var(--amberBg); border: 1px solid rgba(245,158,11,0.45); color: var(--text);
  }
  .banner.show { display: block; }
  .tabs { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
  .tab-btn {
    border: 1px solid var(--border); background: var(--surface); color: var(--muted);
    font-size: 13px; font-weight: 800; padding: 10px; border-radius: 13px; cursor: pointer;
  }
  .tab-btn.active { background: var(--lime); color: var(--limeInk); border-color: var(--lime); }
  .card {
    background: var(--surface); border: 1px solid var(--border); border-radius: 20px; padding: 15px;
    display: flex; flex-direction: column; gap: 11px;
  }
  .card.hero { border-color: rgba(206,250,54,0.38); }
  .row-between { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
  .kicker { font-size: 11px; font-weight: 800; letter-spacing: 0.8px; color: var(--lime); text-transform: uppercase; }
  .muted { color: var(--muted); font-size: 12px; }
  .mono { font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace; }
  .score-row { display: flex; align-items: flex-end; justify-content: space-between; gap: 12px; }
  .batting-team { font-size: 16px; font-weight: 800; margin-bottom: 2px; }
  .big-score { font-size: 56px; font-weight: 900; line-height: 0.96; letter-spacing: -1px; }
  .big-score .wkts { color: var(--muted); font-weight: 700; }
  .need-box { text-align: right; }
  .need-num { font-size: 36px; font-weight: 900; line-height: 1; color: var(--lime); }
  .progress { width: 100%; height: 6px; border-radius: 999px; background: var(--surface2); overflow: hidden; }
  .progress > div { height: 100%; background: var(--lime); border-radius: 999px; transition: width 0.25s ease; }
  .status-box {
    padding: 9px 12px; border-radius: 12px; font-size: 13px; font-weight: 700;
    background: var(--turfBg); border: 1px solid rgba(206,250,54,0.45);
  }
  .flags { display: flex; flex-wrap: wrap; gap: 8px; }
  .flag {
    padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 800;
    background: var(--amberBg); color: var(--amber); border: 1px solid rgba(245,158,11,0.5);
  }
  .flag.sky { background: var(--skyBg); color: var(--sky); border-color: rgba(56,189,248,0.5); }
  .balls { display: flex; gap: 8px; overflow-x: auto; padding-bottom: 2px; }
  .ball {
    width: 38px; height: 38px; border-radius: 50%; flex-shrink: 0;
    display: flex; align-items: center; justify-content: center;
    font-size: 12px; font-weight: 800;
    background: var(--surface2); border: 1px solid var(--border); color: var(--text);
  }
  .ball.empty { background: transparent; border: 1.5px dashed rgba(255,255,255,0.2); }
  .ball.four { background: var(--skyBg); color: var(--sky); border-color: var(--sky); }
  .ball.six { background: var(--lime); color: var(--limeInk); border-color: var(--lime); }
  .ball.wicket { background: var(--coralBg); color: var(--coral); border-color: var(--coral); }
  .ball.extra { background: var(--amberBg); color: var(--amber); border-color: var(--amber); }
  .batters { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
  .batter-card {
    background: var(--surface); border: 1px solid var(--border); border-radius: 16px; padding: 12px;
    display: flex; flex-direction: column; gap: 4px;
  }
  .batter-card.strike { border-color: var(--lime); }
  .batter-lbl { font-size: 10px; font-weight: 800; letter-spacing: 0.7px; color: var(--muted); }
  .batter-card.strike .batter-lbl { color: var(--lime); }
  .batter-name {
    font-size: 14px; font-weight: 800; display: flex; align-items: center; gap: 5px;
    white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  }
  .cap {
    display: inline-block; padding: 1px 5px; border-radius: 5px; font-size: 9px; font-weight: 900;
    background: var(--amberBg); color: var(--amber); border: 1px solid rgba(245,158,11,0.5);
  }
  .batter-runs { font-size: 24px; font-weight: 900; }
  .batter-runs span { font-size: 13px; color: var(--muted); font-weight: 600; margin-left: 4px; }
  table { width: 100%; border-collapse: collapse; font-size: 12.5px; }
  th { text-align: right; color: var(--muted); font-size: 10.5px; padding: 0 4px 8px; border-bottom: 1px solid var(--border); }
  th:first-child, td:first-child { text-align: left; padding-left: 0; }
  td { text-align: right; padding: 7px 4px; border-bottom: 1px solid rgba(255,255,255,0.05); }
  .dismissal { display: block; font-size: 10.5px; color: var(--muted); margin-top: 2px; }
  .inn-tabs { display: flex; gap: 8px; }
  .inn-tab {
    flex: 1; padding: 8px 10px; border-radius: 12px; font-size: 12px; font-weight: 700;
    border: 1px solid var(--border); background: var(--surface); color: var(--muted); cursor: pointer;
  }
  .inn-tab.active { background: var(--turfBg); color: var(--lime); border-color: var(--lime); }
  .footer { text-align: center; font-size: 11px; color: var(--muted); padding-top: 8px; }
  .hidden { display: none !important; }
</style>
</head>
<body>
<div class="wrap">
  <div class="topbar">
    <div class="brand">
      <div class="brand-kicker">TURFBOX · SPECTATOR · READ-ONLY</div>
      <div class="match-title" id="matchTitle">Connecting to live match…</div>
    </div>
    <div class="pill" id="connPill"><span class="dot"></span><span id="connText">JOINING</span></div>
  </div>

  <div class="banner" id="banner"></div>

  <div class="tabs">
    <button class="tab-btn active" id="tabLiveBtn" onclick="setTab(0)">Live Match</button>
    <button class="tab-btn" id="tabCardBtn" onclick="setTab(1)">Scorecard</button>
  </div>

  <div id="liveView" style="display:flex;flex-direction:column;gap:12px;">
    <div class="card hero">
      <div class="row-between">
        <div class="kicker" id="innLabel">1ST INNINGS</div>
        <div class="muted mono" id="viewerCount">0 watching</div>
      </div>
      <div class="score-row">
        <div>
          <div class="batting-team" id="batTeam">—</div>
          <div class="big-score"><span id="scoreRuns">0</span><span class="wkts" id="scoreWkts">/0</span></div>
          <div class="muted mono" id="oversCrr" style="margin-top:4px;">0.0 ov · CRR 0.00</div>
        </div>
        <div class="need-box">
          <div class="muted" id="rightKicker" style="font-size:10px;font-weight:800;letter-spacing:0.8px;">LEFT</div>
          <div class="need-num" id="rightVal">—</div>
          <div class="muted" id="rightSub"></div>
        </div>
      </div>
      <div class="progress"><div id="progBar" style="width:3%;"></div></div>
      <div class="status-box hidden" id="resultBox"></div>
    </div>

    <div class="flags hidden" id="flagsRow"></div>

    <div class="card">
      <div class="row-between">
        <div style="font-weight:800;font-size:14px;" id="overTitle">Over 1</div>
        <div class="mono" style="font-weight:800;color:var(--lime);" id="overRuns">+0 runs</div>
      </div>
      <div class="balls" id="overBalls"></div>
    </div>

    <div class="batters">
      <div class="batter-card strike">
        <div class="batter-lbl">ON STRIKE</div>
        <div class="batter-name" id="strikerName">—</div>
        <div class="batter-runs" id="strikerRuns">0<span>(0)</span></div>
        <div class="muted" id="strikerBounds">0×4 · 0×6</div>
      </div>
      <div class="batter-card">
        <div class="batter-lbl">NON-STRIKER</div>
        <div class="batter-name" id="nonStrikerName">—</div>
        <div class="batter-runs" id="nonStrikerRuns">0<span>(0)</span></div>
        <div class="muted" id="nonStrikerBounds">0×4 · 0×6</div>
      </div>
    </div>

    <div class="card">
      <div class="row-between">
        <div style="font-weight:800;font-size:14px;" id="bowlerName">Bowler</div>
        <div class="mono muted" style="font-weight:800;font-size:13px;" id="bowlerFigs">0.0 – 0 – 0 – 0</div>
      </div>
    </div>

    <div class="card hidden" id="inn1Mini">
      <div class="row-between">
        <div class="muted" id="inn1MiniTeam">1st Innings</div>
        <div class="mono" style="font-weight:800;" id="inn1MiniScore">0/0</div>
      </div>
    </div>
  </div>

  <div id="cardView" class="hidden" style="display:flex;flex-direction:column;gap:12px;">
    <div class="inn-tabs hidden" id="innTabs"></div>
    <div class="card">
      <table>
        <thead><tr><th>BATTER</th><th>R</th><th>B</th><th>4s</th><th>6s</th><th>SR</th></tr></thead>
        <tbody id="batBody"></tbody>
      </table>
      <div class="muted" id="extrasLine"></div>
    </div>
    <div class="card">
      <table>
        <thead><tr><th>BOWLER</th><th>O</th><th>M</th><th>R</th><th>W</th><th>EC</th></tr></thead>
        <tbody id="bowlBody"></tbody>
      </table>
    </div>
    <div class="card hidden" id="fowCard">
      <div class="muted" style="font-size:10.5px;font-weight:800;letter-spacing:0.8px;">FALL OF WICKETS</div>
      <div class="mono" style="font-size:12px;line-height:1.5;" id="fowText"></div>
    </div>
  </div>

  <div class="footer">TurfBox · Offline Wi-Fi / Hotspot Live View · Read-Only</div>
</div>

<script>
let latest = null;
let currentTab = 0;
let cardInnIdx = 0;
let ws = null;
let ended = false;
let retryDelay = 1000;

function esc(s) {
  return String(s == null ? '' : s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}

function setTab(idx) {
  currentTab = idx;
  document.getElementById('tabLiveBtn').classList.toggle('active', idx === 0);
  document.getElementById('tabCardBtn').classList.toggle('active', idx === 1);
  document.getElementById('liveView').classList.toggle('hidden', idx !== 0);
  document.getElementById('cardView').classList.toggle('hidden', idx !== 1);
  if (latest) render(latest);
}

function setCardInn(idx) {
  cardInnIdx = idx;
  if (latest) renderScorecard(latest);
}

function setConn(state, msg) {
  const pill = document.getElementById('connPill');
  const txt = document.getElementById('connText');
  const banner = document.getElementById('banner');
  pill.className = 'pill' + (state === 'live' ? ' live' : state === 'retry' ? ' retry' : '');
  txt.textContent = state === 'live' ? 'LIVE' : state === 'retry' ? 'RETRY' : state === 'ended' ? 'ENDED' : 'JOINING';
  if (msg) {
    banner.textContent = msg;
    banner.classList.add('show');
  } else {
    banner.classList.remove('show');
  }
}

const capTag = (name, cap) => (name && cap && name.toLowerCase() === cap.toLowerCase()) ? ' <span class="cap">C</span>' : '';
function render(s) {
  latest = s;
  const inn = (s.activeInningsNumber === 2 && s.innings2) ? s.innings2 : s.innings1;
  document.getElementById('matchTitle').textContent = s.teamAName + ' vs ' + s.teamBName;
  document.getElementById('innLabel').textContent = s.target != null
    ? ('2ND INNINGS · TARGET ' + s.target)
    : ('1ST INNINGS · ' + s.totalOvers + ' OVERS');
  document.getElementById('viewerCount').textContent = (s.viewerCount || 0) + ' watching';
  document.getElementById('batTeam').textContent = inn.battingTeamName;
  document.getElementById('scoreRuns').textContent = inn.totalRuns;
  document.getElementById('scoreWkts').textContent = '/' + inn.wickets;
  document.getElementById('oversCrr').textContent = inn.oversFormatted + ' ov · CRR ' + Number(inn.currentRunRate || 0).toFixed(2);

  if (s.runsNeeded != null && s.ballsRemaining != null && !s.isMatchOver) {
    document.getElementById('rightKicker').textContent = 'NEED';
    document.getElementById('rightVal').textContent = s.runsNeeded;
    const rrr = s.requiredRunRate != null ? (' · RRR ' + Number(s.requiredRunRate).toFixed(2)) : '';
    document.getElementById('rightSub').textContent = 'off ' + s.ballsRemaining + 'b' + rrr;
  } else {
    document.getElementById('rightKicker').textContent = s.isMatchOver ? 'STATUS' : 'LEFT';
    document.getElementById('rightVal').textContent = s.isMatchOver ? 'FT' : (inn.remainingBalls + 'b');
    document.getElementById('rightSub').textContent = '';
  }

  let pct = 3;
  if (s.target != null && s.target > 0) {
    pct = Math.max(3, Math.min(100, (inn.totalRuns / s.target) * 100));
  } else {
    const tot = Math.max(1, inn.totalOversLimit * 6);
    pct = Math.max(3, Math.min(100, ((tot - inn.remainingBalls) / tot) * 100));
  }
  document.getElementById('progBar').style.width = pct.toFixed(1) + '%';

  const resBox = document.getElementById('resultBox');
  if (s.isMatchOver || s.isInningsBreak) {
    resBox.textContent = s.isMatchOver
      ? (s.resultText || 'Match Completed')
      : ('Innings Break · Target ' + (s.innings1.totalRuns + 1) + ' runs');
    resBox.classList.remove('hidden');
  } else {
    resBox.classList.add('hidden');
  }

  const flags = [];
  if (s.masterOverActiveNow) flags.push('<span class="flag">' + (s.masterOverMultiplier || 2) + '× MASTER OVER</span>');
  if (inn.isFreeHit) flags.push('<span class="flag">FREE HIT</span>');
  if (inn.isLastManActive) flags.push('<span class="flag sky">LAST WICKET</span>');
  const flagsRow = document.getElementById('flagsRow');
  flagsRow.innerHTML = flags.join('');
  flagsRow.classList.toggle('hidden', flags.length === 0);

  document.getElementById('overTitle').textContent = 'Over ' + inn.currentOverNumber;
  document.getElementById('overRuns').textContent = (inn.currentOverRuns >= 0 ? '+' : '') + inn.currentOverRuns + ' runs';
  const ballsHtml = (inn.currentOverBalls || []).map(b => {
    const cls = b.w ? 'wicket' : b.s ? 'six' : b.f ? 'four' : b.e ? 'extra' : '';
    return '<div class="ball mono ' + cls + '">' + esc(b.l) + '</div>';
  });
  for (let i = 0; i < (inn.emptySlotsInOver || 0); i++) {
    ballsHtml.push('<div class="ball empty"></div>');
  }
  document.getElementById('overBalls').innerHTML = ballsHtml.join('');

  const batCap = inn.battingTeamName === s.teamAName ? s.teamACaptain : s.teamBCaptain;
  const bowlCap = inn.bowlingTeamName === s.teamAName ? s.teamACaptain : s.teamBCaptain;
  const batters = inn.batters || [];
  const st = batters.find(b => b.n === inn.striker);
  const nst = batters.find(b => b.n === inn.nonStriker);

  document.getElementById('strikerName').innerHTML = esc(inn.striker || '—') + capTag(inn.striker, batCap);
  document.getElementById('strikerRuns').innerHTML = (st ? st.r : 0) + '<span class="mono">(' + (st ? st.b : 0) + ')</span>';
  document.getElementById('strikerBounds').textContent = (st ? st.f : 0) + '×4 · ' + (st ? st.s : 0) + '×6';

  const nsLabel = inn.nonStriker || '—';
  document.getElementById('nonStrikerName').innerHTML = esc(nsLabel) + capTag(inn.nonStriker, batCap);
  document.getElementById('nonStrikerRuns').innerHTML = (nst ? nst.r : 0) + '<span class="mono">(' + (nst ? nst.b : 0) + ')</span>';
  document.getElementById('nonStrikerBounds').textContent = (nst ? nst.f : 0) + '×4 · ' + (nst ? nst.s : 0) + '×6';

  const bw = (inn.bowlers || []).find(x => x.n === inn.currentBowler);
  document.getElementById('bowlerName').innerHTML = esc(inn.currentBowler || 'Bowler') + capTag(inn.currentBowler, bowlCap);
  document.getElementById('bowlerFigs').textContent = bw
    ? (bw.ov + ' – ' + bw.m + ' – ' + bw.r + ' – ' + bw.w)
    : '0.0 – 0 – 0 – 0';

  const inn1Mini = document.getElementById('inn1Mini');
  if (s.innings2) {
    document.getElementById('inn1MiniTeam').textContent = '1st Inn · ' + s.innings1.battingTeamName;
    document.getElementById('inn1MiniScore').textContent = s.innings1.totalRuns + '/' + s.innings1.wickets + ' (' + s.innings1.oversFormatted + ')';
    inn1Mini.classList.remove('hidden');
  } else {
    inn1Mini.classList.add('hidden');
  }

  if (currentTab === 1) renderScorecard(s);
}

function renderScorecard(s) {
  const list = s.innings2 ? [s.innings1, s.innings2] : [s.innings1];
  if (cardInnIdx >= list.length) cardInnIdx = 0;
  const tabsEl = document.getElementById('innTabs');
  if (list.length > 1) {
    tabsEl.classList.remove('hidden');
    tabsEl.innerHTML = list.map((it, i) =>
      '<button class="inn-tab' + (i === cardInnIdx ? ' active' : '') + '" onclick="setCardInn(' + i + ')">' +
      esc(it.battingTeamName) + ' (' + it.totalRuns + '/' + it.wickets + ')</button>'
    ).join('');
  } else {
    tabsEl.classList.add('hidden');
  }

  const inn = list[cardInnIdx];
  const batCap = inn.battingTeamName === s.teamAName ? s.teamACaptain : s.teamBCaptain;
  const batted = (inn.batters || []).filter(b => b.db || b.n === inn.striker || b.n === inn.nonStriker);
  document.getElementById('batBody').innerHTML = batted.length ? batted.map(b => {
    const sr = b.b > 0 ? Math.round((b.r * 100) / b.b) : 0;
    const star = b.n === inn.striker ? '*' : '';
    const cap = (batCap && b.n.toLowerCase() === batCap.toLowerCase()) ? ' <span class="cap">C</span>' : '';
    return '<tr><td><strong>' + esc(b.n + star) + '</strong>' + cap + '<span class="dismissal">' + esc(b.d || 'not out') + '</span></td>' +
      '<td class="mono"><strong>' + b.r + '</strong></td><td class="mono">' + b.b + '</td><td class="mono">' + b.f + '</td><td class="mono">' + b.s + '</td><td class="mono">' + sr + '</td></tr>';
  }).join('') : '<tr><td colspan="6" class="muted">No batting stats yet.</td></tr>';

  const ex = inn.extras || {t:0,wd:0,nb:0,b:0,lb:0};
  document.getElementById('extrasLine').textContent = 'Extras: ' + ex.t + ' (wd ' + ex.wd + ', nb ' + ex.nb + ', b ' + ex.b + ', lb ' + ex.lb + ')';

  const bowlers = inn.bowlers || [];
  document.getElementById('bowlBody').innerHTML = bowlers.length ? bowlers.map(bw =>
    '<tr><td><strong>' + esc(bw.n) + '</strong>' + capTag(bw.n, inn.bowlingTeamName === s.teamAName ? s.teamACaptain : s.teamBCaptain) + '</td><td class="mono">' + esc(bw.ov) + '</td><td class="mono">' + bw.m + '</td><td class="mono">' + bw.r + '</td>' +
    '<td class="mono" style="color:' + (bw.w > 0 ? 'var(--coral)' : 'var(--text)') + ';font-weight:800;">' + bw.w + '</td><td class="mono">' + Number(bw.ec || 0).toFixed(1) + '</td></tr>'
  ).join('') : '<tr><td colspan="6" class="muted">No overs bowled yet.</td></tr>';

  const fow = inn.fow || [];
  const fowCard = document.getElementById('fowCard');
  if (fow.length) {
    fowCard.classList.remove('hidden');
    document.getElementById('fowText').textContent = fow.map(f => f.wn + '-' + f.sc + ' (' + f.bn + ', ' + f.ov + ')').join('  ·  ');
  } else {
    fowCard.classList.add('hidden');
  }
}

function connectWs() {
  if (ended) return;
  const proto = location.protocol === 'https:' ? 'wss://' : 'ws://';
  try {
    ws = new WebSocket(proto + location.host + '/live');
    ws.onopen = () => { retryDelay = 1000; setConn('live', ''); };
    ws.onmessage = (ev) => {
      try {
        const msg = JSON.parse(ev.data);
        if (msg.type === 'snapshot' && msg.payload) {
          setConn('live', '');
          render(msg.payload);
        } else if (msg.type === 'ended') {
          ended = true;
          setConn('ended', 'The scorer stopped the live broadcast.');
        }
      } catch (_) {}
    };
    ws.onclose = () => {
      if (ended) return;
      setConn('retry', 'Connection interrupted · Reconnecting automatically…');
      setTimeout(connectWs, retryDelay);
      retryDelay = Math.min(5000, retryDelay * 2);
    };
    ws.onerror = () => { try { ws.close(); } catch (_) {} };
  } catch (_) {
    setTimeout(connectWs, retryDelay);
  }
}

// Initial fast HTTP snapshot fetch + live WebSocket stream
fetch('/snapshot').then(r => r.ok ? r.json() : null).then(d => { if (d) render(d); }).catch(() => {});
connectWs();
</script>
</body>
</html>
""".trimIndent()
}
