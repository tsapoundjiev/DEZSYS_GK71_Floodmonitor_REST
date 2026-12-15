/*
 * FloodMonitor – Webclient (jQuery)
 *
 * 1. Stationen laden und ins Auswahlfeld schreiben.
 * 2. Fuer die gewaehlte Station den aktuellsten Messwert und den Verlauf laden.
 * 3. Jede Anfrage schickt den Accept-Header des gewaehlten Formats (JSON oder XML).
 *    Die Antwort wird in beiden Faellen in dieselben JavaScript-Objekte umgewandelt.
 * 4. Alle 10 Sekunden wird automatisch neu geladen.
 */

const API = '/api/v1';
const REFRESH_MS = 10000;
const LIMIT = 50;

let stations = [];

/* ---------- Anfragen ---------- */

/** GET mit Accept-Header. Liefert die Daten (JSON-Objekt oder XML-Dokument). */
function apiGet(path, params) {
    const format = $('#format').val();
    return $.ajax({
        url: API + path,
        data: params,
        headers: { Accept: format },
        dataType: format === 'application/xml' ? 'xml' : 'json'
    });
}

/** Nur Parameter mitschicken, die auch gesetzt sind. */
function cleanParams(params) {
    const result = {};
    $.each(params, (key, value) => { if (value) result[key] = value; });
    return result;
}

/** Fehlermeldung aus der ErrorResponse des Servers holen (JSON oder XML). */
function errorText(xhr) {
    if (xhr.status === 0) {
        return 'Server nicht erreichbar. Läuft die Anwendung auf Port 8080?';
    }
    let message = '';
    try {
        const type = xhr.getResponseHeader('Content-Type') || '';
        if (type.includes('json')) message = JSON.parse(xhr.responseText).message;
        if (type.includes('xml')) message = $($.parseXML(xhr.responseText)).find('error > message').text();
    } catch (e) { /* keine lesbare Fehlermeldung */ }
    return (message || 'Unerwarteter Fehler') + ' (HTTP ' + xhr.status + ')';
}

/* ---------- JSON und XML in dieselben Objekte umwandeln ---------- */

function isXml(data) {
    return data && data.nodeType === 9; // 9 = XML-Dokument
}

/** <measurement><waterLevel>318.4</waterLevel>...</measurement>  ->  {waterLevel: "318.4", ...} */
function xmlToObject(element) {
    const obj = {};
    $(element).children().each(function () {
        obj[this.nodeName] = $(this).children().length ? xmlToObject(this) : $(this).text();
    });
    return obj;
}

/** Alle Eintraege einer Liste, z.B. alle <station> unter <stations>. */
function listFrom(data, jsonKey, xmlName) {
    if (isXml(data)) {
        return $(data.documentElement).children(xmlName).map((i, el) => xmlToObject(el)).get();
    }
    return data[jsonKey];
}

function singleFrom(data) {
    return isXml(data) ? xmlToObject(data.documentElement) : data;
}

/* ---------- Formatierung ---------- */

function number(value, digits) {
    if (value === undefined || value === null || value === '') return '–';
    return Number(value).toFixed(digits);
}

function time(iso) {
    return iso ? new Date(iso).toLocaleString('de-AT') : '–';
}

function esc(value) {
    return $('<div>').text(value ?? '').html();
}

/** Warnstufe als farbiges Kaestchen */
function levelTag(level) {
    return `<span class="level ${esc(level)}">${esc(level)}</span>`;
}

function stationLabel(id) {
    const s = stations.find(st => st.id === id);
    return s ? `${s.name} ${s.river}` : id;
}

/* ---------- Laden und Anzeigen ---------- */

function loadStations() {
    return apiGet('/stations').then(data => {
        stations = listFrom(data, 'stations', 'station');
        const $select = $('#station');
        const selected = $select.val();
        $select.html(stations.map(s =>
            `<option value="${esc(s.id)}">${esc(s.name)} (${esc(s.river)})</option>`).join(''));
        if (selected) $select.val(selected);
    });
}

function loadCurrent(stationId) {
    return apiGet(`/stations/${stationId}/measurements/latest`).then(
        data => {
            const m = singleFrom(data);
            $('#current').html(`
                <div class="values">
                    <div><span>${esc(stationLabel(m.stationId))}</span><b class="big">${number(m.waterLevel, 1)} cm</b></div>
                    <div><span>Warnstufe</span><b>${levelTag(m.warningLevel)}</b></div>
                    <div><span>Durchfluss</span><b>${number(m.flowRate, 1)} m³/s</b></div>
                    <div><span>Niederschlag</span><b>${number(m.rainfall, 1)} mm/h</b></div>
                    <div><span>Akku</span><b>${number(m.batteryLevel, 0)} %</b></div>
                    <div><span>Gemessen</span><b>${time(m.timestamp)}</b></div>
                </div>`);
        },
        xhr => {
            // 404 = Station hat noch keine Messwerte (z.B. deaktiviert) -> kein echter Fehler
            if (xhr.status === 404) {
                $('#current').html(`<p>${esc(stationLabel(stationId))}: noch keine Messwerte ${levelTag('UNKNOWN')}</p>`);
                return;
            }
            return $.Deferred().reject(xhr);
        });
}

function loadHistory(stationId) {
    const params = cleanParams({
        from: toUtc($('#from').val()),
        to: toUtc($('#to').val()),
        warningLevel: $('#level').val(),
        limit: LIMIT
    });
    return apiGet(`/stations/${stationId}/measurements`, params).then(
        data => {
            const list = listFrom(data, 'measurements', 'measurement');
            if (list.length === 0) {
                $('#rows').html('<tr><td colspan="8" class="empty">Keine Messwerte für diese Filter.</td></tr>');
                return;
            }
            $('#rows').html(list.map(m => `
                <tr>
                    <td>${esc(stationLabel(m.stationId))}</td>
                    <td>${time(m.timestamp)}</td>
                    <td>${number(m.waterLevel, 1)}</td>
                    <td>${number(m.flowRate, 1)}</td>
                    <td>${number(m.rainfall, 1)}</td>
                    <td>${number(m.batteryLevel, 0)}</td>
                    <td>${esc(m.status)}</td>
                    <td>${levelTag(m.warningLevel)}</td>
                </tr>`).join(''));
        },
        xhr => {
            $('#rows').html('<tr><td colspan="8" class="empty">Messwerte konnten nicht geladen werden.</td></tr>');
            return $.Deferred().reject(xhr);
        });
}

/** datetime-local ist Ortszeit ohne Zeitzone -> fuer die API in UTC umwandeln (ISO-8601 mit Z). */
function toUtc(value) {
    return value ? new Date(value).toISOString() : '';
}

let loading = false;

function refresh() {
    if (loading) return;
    loading = true;
    $('#status').text('Lädt …');

    loadStations()
        .then(() => {
            const id = $('#station').val();
            return $.when(loadCurrent(id), loadHistory(id));
        })
        .done(() => {
            $('#error').attr('hidden', true);
            $('#status').text('Zuletzt aktualisiert: ' + new Date().toLocaleTimeString('de-AT')
                + ' (' + $('#format option:selected').text() + ', automatisch alle 10 s)');
        })
        .fail(xhr => {
            $('#error').text('Fehler: ' + errorText(xhr)).removeAttr('hidden');
            $('#status').text('');
        })
        .always(() => { loading = false; });
}

$(function () {
    $('#controls').on('submit', event => { event.preventDefault(); refresh(); });
    $('#station, #format').on('change', refresh);
    setInterval(refresh, REFRESH_MS);
    refresh();
});
