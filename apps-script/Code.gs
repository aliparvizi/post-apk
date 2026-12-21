// لیبل پستی: پل جیمیل (Google Apps Script)
// فقط ایمیل‌های فرستنده‌ی SENDER را می‌خواند و کد رهگیری، نام گیرنده و نشانی مقصد را برمی‌گرداند.
var KEY = '__KEY__';
var SENDER = 'webpofficemail@post.ir';

function doGet(e) {
  var p = (e && e.parameter) || {};
  if (p.key !== KEY) return out({ error: 'کلید نادرست است' });
  var days = Math.max(1, Math.min(90, Number(p.days) || 30));
  return out({ email: Session.getEffectiveUser().getEmail(), items: collect(days) });
}

function out(o) {
  return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);
}

function digits(s) {
  return String(s).replace(/[۰-۹]/g, function (d) { return d.charCodeAt(0) - 1776; })
                  .replace(/[٠-٩]/g, function (d) { return d.charCodeAt(0) - 1632; });
}

// متن ایمیل مرسوله‌ی تکی: «گیرنده: ...»، «به مقصد: ...» و شماره‌ی ۲۴ رقمی مرسوله
function parseSingle(body) {
  var t = digits(body);
  var code = (t.match(/(?:^|\D)(\d{24})(?:\D|$)/) || [])[1];
  var name = (t.match(/گیرنده[\s\u200e\u200f]*[:：][\s\u200e\u200f]*([^\n\r]+)/) || [])[1];
  var addr = (t.match(/به مقصد[\s\u200e\u200f]*[:：][\s\u200e\u200f]*([^\n\r]+)/) || [])[1];
  if (!code || !name) return null;
  return { code: code, name: name.replace(/[\u200e\u200f]/g, '').trim(), address: (addr || '').replace(/[\u200e\u200f]/g, '').trim() };
}

function collect(days) {
  var threads = GmailApp.search('from:' + SENDER + ' newer_than:' + days + 'd', 0, 100);
  var seen = {}, items = [];
  threads.forEach(function (t) {
    t.getMessages().forEach(function (m) {
      if (m.getFrom().indexOf(SENDER) < 0) return;
      var r = parseSingle(m.getPlainBody());
      if (!r || seen[r.code]) return;
      seen[r.code] = true;
      r.at = m.getDate().getTime();
      items.push(r);
    });
  });
  items.sort(function (a, b) { return a.at - b.at; });
  return items;
}

// فقط برای بررسی PDF انبوه؛ نتیجه را در «Execution log» می‌بینید. (سرویس Drive API باید در Services اضافه شود.)
function debugLastPdf() {
  var threads = GmailApp.search('from:' + SENDER + ' has:attachment filename:pdf newer_than:30d', 0, 1);
  if (!threads.length) { Logger.log('PDF پیدا نشد'); return; }
  var msgs = threads[0].getMessages();
  for (var i = msgs.length - 1; i >= 0; i--) {
    var atts = msgs[i].getAttachments().filter(function (a) { return /pdf/i.test(a.getContentType()); });
    if (!atts.length) continue;
    try {
      var f = Drive.Files.insert({ title: 'tmp-ocr', mimeType: 'application/vnd.google-apps.document' }, atts[0], { ocr: true, ocrLanguage: 'fa', convert: true });
      Logger.log(DocumentApp.openById(f.id).getBody().getText());
      Drive.Files.remove(f.id);
    } catch (err) { Logger.log('خطا: ' + err); }
    return;
  }
}
