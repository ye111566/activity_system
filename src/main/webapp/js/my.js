(function () {
    var rows = document.getElementById('rows');

    function statusOf(item) {
        if (item.status === 'cancelled') {
            return '已取消报名';
        }
        if (item.activityStatus === 'cancelled') {
            return '活动已取消';
        }
        if (item.checkinTime) {
            return '已签到';
        }
        if (parseTime(item.endTime) < new Date()) {
            return '未签到';
        }
        return '已报名';
    }

    function row(item) {
        var state = statusOf(item);
        var className = 'badge';
        if (state === '已签到' || state === '已报名') {
            className = 'badge open';
        } else if (state === '已取消报名' || state === '活动已取消' || state === '未签到') {
            className = 'badge cancel';
        }
        return '<tr>' +
            '<td class="wrap"><a href="activity.html?id=' + item.activityId + '">' +
            esc(item.activityTitle) + '</a></td>' +
            '<td>' + esc(item.category) + '</td>' +
            '<td>' + formatTime(item.startTime) + ' 到 ' + formatTime(item.endTime) + '</td>' +
            '<td>' + esc(item.location) + '</td>' +
            '<td>' + formatTime(item.signTime) + '</td>' +
            '<td><span class="' + className + '">' + state + '</span></td>' +
            '<td>' + formatTime(item.checkinTime) + '</td>' +
            '<td><a class="btn small" href="activity.html?id=' + item.activityId + '">查看</a></td>' +
            '</tr>';
    }

    async function load() {
        var result = await apiGet('api/signups');
        if (result.status === 401) {
            location.replace('index.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            rows.innerHTML = '<tr><td colspan="8">' + esc(result.body.message || '加载失败') + '</td></tr>';
            return;
        }
        var list = result.body.data || [];
        if (list.length === 0) {
            rows.innerHTML = '<tr><td colspan="8">还没有报名记录 <a href="activities.html">去看看活动</a></td></tr>';
            return;
        }
        rows.innerHTML = list.map(row).join('');
    }

    initPage().then(function (user) {
        if (user) {
            load();
        }
    });
})();
