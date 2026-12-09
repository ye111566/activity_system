(function () {
    var form = document.getElementById('activityForm');
    var formPanel = document.getElementById('formPanel');
    var formTitle = document.getElementById('formTitle');
    var submitBtn = document.getElementById('submitBtn');
    var cancelEditBtn = document.getElementById('cancelEditBtn');
    var fTitle = document.getElementById('fTitle');
    var fCategory = document.getElementById('fCategory');
    var fLocation = document.getElementById('fLocation');
    var fCapacity = document.getElementById('fCapacity');
    var fCode = document.getElementById('fCode');
    var fSignStart = document.getElementById('fSignStart');
    var fSignEnd = document.getElementById('fSignEnd');
    var fStart = document.getElementById('fStart');
    var fEnd = document.getElementById('fEnd');
    var fDesc = document.getElementById('fDesc');

    var activityRows = document.getElementById('activityRows');
    var signupPanel = document.getElementById('signupPanel');
    var signupRows = document.getElementById('signupRows');
    var signupTitle = document.getElementById('signupTitle');

    var activities = [];
    var editingId = 0;
    var currentActivityId = 0;

    function adminState(a) {
        var now = new Date();
        if (a.status === 'cancelled') {
            return '已取消';
        }
        if (a.ended) {
            return '已结束';
        }
        if (now >= parseTime(a.startTime) && now <= parseTime(a.endTime)) {
            return '进行中';
        }
        if (now < parseTime(a.signStart)) {
            return '未开始';
        }
        if (now <= parseTime(a.signEnd)) {
            return '报名中';
        }
        return '报名已截止';
    }

    function stateBadge(state) {
        if (state === '报名中' || state === '进行中') {
            return 'badge open';
        }
        if (state === '已取消') {
            return 'badge cancel';
        }
        return 'badge';
    }

    function renderActivities() {
        if (activities.length === 0) {
            activityRows.innerHTML = '<tr><td colspan="7">还没有活动</td></tr>';
            return;
        }
        activityRows.innerHTML = activities.map(function (a) {
            var state = adminState(a);
            var buttons = '<button class="btn small" data-act="signups" data-id="' + a.id + '">名单</button>';
            if (a.status !== 'cancelled') {
                buttons += '<button class="btn small" data-act="edit" data-id="' + a.id + '">编辑</button>';
                buttons += '<button class="btn small danger" data-act="cancel" data-id="' + a.id + '">取消</button>';
            }
            return '<tr>' +
                '<td class="wrap">' + esc(a.title) + '</td>' +
                '<td>' + esc(a.category) + '</td>' +
                '<td>' + formatTime(a.startTime) + ' 到 ' + formatTime(a.endTime) + '</td>' +
                '<td>' + a.signupCount + ' / ' + a.capacity + '</td>' +
                '<td>' + esc(a.signCode) + '</td>' +
                '<td><span class="' + stateBadge(state) + '">' + state + '</span></td>' +
                '<td><div class="list-actions">' + buttons + '</div></td>' +
                '</tr>';
        }).join('');
    }

    function renderSignups(list) {
        if (list.length === 0) {
            signupRows.innerHTML = '<tr><td colspan="7">这个活动还没有人报名</td></tr>';
            return;
        }
        signupRows.innerHTML = list.map(function (s) {
            var state = '已报名';
            var cls = 'badge open';
            if (s.status === 'cancelled') {
                state = '已取消报名';
                cls = 'badge cancel';
            } else if (s.activityStatus === 'cancelled') {
                state = '活动已取消';
                cls = 'badge cancel';
            } else if (s.checkinTime) {
                state = '已签到';
            } else if (parseTime(s.endTime) < new Date()) {
                state = '未签到';
                cls = 'badge cancel';
            }
            var type = s.checkinType === 'code' ? '签到码' : (s.checkinType === 'admin' ? '后台补签' : '-');
            var action = '';
            if (s.status === 'signed' && !s.checkinTime && s.activityStatus !== 'cancelled') {
                action = '<button class="btn small" data-act="checkin" data-user="' + esc(s.username) + '">补签</button>';
            }
            return '<tr>' +
                '<td>' + esc(s.realName) + '</td>' +
                '<td>' + esc(s.username) + '</td>' +
                '<td>' + formatTime(s.signTime) + '</td>' +
                '<td><span class="' + cls + '">' + state + '</span></td>' +
                '<td>' + formatTime(s.checkinTime) + '</td>' +
                '<td>' + type + '</td>' +
                '<td>' + action + '</td>' +
                '</tr>';
        }).join('');
    }

    async function loadStats() {
        var result = await apiGet('api/admin/stats');
        if (result.body.code !== 'SUCCESS') {
            return;
        }
        var list = result.body.data || [];
        var signupTotal = 0;
        var checkinTotal = 0;
        list.forEach(function (item) {
            signupTotal += item.signupCount;
            checkinTotal += item.checkinCount;
        });
        document.getElementById('statActivities').textContent = list.length;
        document.getElementById('statSignups').textContent = signupTotal;
        document.getElementById('statCheckins').textContent = checkinTotal;
        document.getElementById('statRate').textContent =
            signupTotal === 0 ? '0%' : Math.round(checkinTotal * 100 / signupTotal) + '%';
    }

    async function loadActivities() {
        var result = await apiGet('api/admin/activities');
        if (result.status === 401) {
            location.replace('index.html');
            return;
        }
        if (result.status === 403) {
            location.replace('activities.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            toast(result.body.message || '加载活动失败', true);
            return;
        }
        activities = result.body.data || [];
        renderActivities();
    }

    async function loadSignups(activityId) {
        var result = await apiGet('api/admin/signups?activityId=' + activityId);
        if (result.body.code !== 'SUCCESS') {
            signupRows.innerHTML = '<tr><td colspan="7">' + esc(result.body.message || '加载失败') + '</td></tr>';
            return;
        }
        renderSignups(result.body.data || []);
    }

    function loadAll() {
        loadStats();
        loadActivities();
    }

    function fillForm(a) {
        editingId = a.id;
        fTitle.value = a.title;
        fCategory.value = a.category;
        fLocation.value = a.location;
        fCapacity.value = a.capacity;
        fCode.value = a.signCode;
        fSignStart.value = toInputTime(a.signStart);
        fSignEnd.value = toInputTime(a.signEnd);
        fStart.value = toInputTime(a.startTime);
        fEnd.value = toInputTime(a.endTime);
        fDesc.value = a.description;
        formTitle.textContent = '修改活动';
        submitBtn.textContent = '保存修改';
        cancelEditBtn.hidden = false;
        formPanel.scrollIntoView({ behavior: 'smooth' });
    }

    function resetForm() {
        editingId = 0;
        form.reset();
        fCapacity.value = 50;
        formTitle.textContent = '发布活动';
        submitBtn.textContent = '发布活动';
        cancelEditBtn.hidden = true;
    }

    function findActivity(id) {
        return activities.filter(function (a) {
            return a.id === id;
        })[0];
    }

    async function cancelActivity(a) {
        if (!confirm('确定取消活动「' + a.title + '」吗')) {
            return;
        }
        var result = await apiPost('api/admin/activities', { action: 'cancel', id: a.id });
        if (result.body.code === 'SUCCESS') {
            toast('活动已取消');
            if (currentActivityId === a.id) {
                signupPanel.hidden = true;
            }
            loadAll();
        } else {
            toast(result.body.message || '取消失败', true);
        }
    }

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        var data = {
            action: 'save',
            id: editingId,
            title: fTitle.value.trim(),
            category: fCategory.value,
            location: fLocation.value.trim(),
            capacity: fCapacity.value,
            signCode: fCode.value.trim(),
            description: fDesc.value.trim(),
            signStart: fSignStart.value,
            signEnd: fSignEnd.value,
            startTime: fStart.value,
            endTime: fEnd.value
        };
        if (!data.title || !data.location || !data.signStart || !data.signEnd
            || !data.startTime || !data.endTime) {
            toast('请把活动名称 地点和时间填完', true);
            return;
        }
        submitBtn.disabled = true;
        var result = await apiPost('api/admin/activities', data);
        submitBtn.disabled = false;
        if (result.body.code === 'SUCCESS') {
            toast(result.body.message);
            resetForm();
            loadAll();
        } else {
            toast(result.body.message || '保存失败', true);
        }
    });

    activityRows.addEventListener('click', function (event) {
        var btn = event.target.closest('button[data-act]');
        if (!btn) {
            return;
        }
        var id = Number(btn.getAttribute('data-id'));
        var a = findActivity(id);
        if (!a) {
            return;
        }
        var act = btn.getAttribute('data-act');
        if (act === 'edit') {
            fillForm(a);
        } else if (act === 'cancel') {
            cancelActivity(a);
        } else if (act === 'signups') {
            currentActivityId = a.id;
            signupTitle.textContent = a.title + ' 的报名名单';
            signupPanel.hidden = false;
            loadSignups(a.id);
            signupPanel.scrollIntoView({ behavior: 'smooth' });
        }
    });

    signupRows.addEventListener('click', async function (event) {
        var btn = event.target.closest('button[data-act="checkin"]');
        if (!btn) {
            return;
        }
        var username = btn.getAttribute('data-user');
        btn.disabled = true;
        var result = await apiPost('api/admin/signups', {
            activityId: currentActivityId,
            username: username
        });
        if (result.body.code === 'SUCCESS') {
            toast('补签成功');
            loadSignups(currentActivityId);
            loadAll();
        } else {
            toast(result.body.message || '补签失败', true);
            btn.disabled = false;
        }
    });

    cancelEditBtn.addEventListener('click', resetForm);

    document.getElementById('closeSignupBtn').addEventListener('click', function () {
        signupPanel.hidden = true;
    });

    document.getElementById('refreshBtn').addEventListener('click', loadAll);

    initPage(true).then(function (user) {
        if (user) {
            loadAll();
        }
    });
})();
