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
    var fSignStart = document.getElementById('fSignStart');
    var fSignEnd = document.getElementById('fSignEnd');
    var fStart = document.getElementById('fStart');
    var fEnd = document.getElementById('fEnd');
    var fDesc = document.getElementById('fDesc');

    var activityRows = document.getElementById('activityRows');
    var checkinPanel = document.getElementById('checkinPanel');
    var checkinTitle = document.getElementById('checkinTitle');
    var sessionInfo = document.getElementById('sessionInfo');
    var sessionCode = document.getElementById('sessionCode');
    var sessionEnd = document.getElementById('sessionEnd');
    var checkinForm = document.getElementById('checkinForm');
    var codeMode = document.getElementById('codeMode');
    var fixedCodeField = document.getElementById('fixedCodeField');
    var fixedCode = document.getElementById('fixedCode');
    var minutes = document.getElementById('minutes');
    var publishBtn = document.getElementById('publishBtn');

    var attendeePanel = document.getElementById('attendeePanel');
    var attendeeTitle = document.getElementById('attendeeTitle');
    var attendeeRows = document.getElementById('attendeeRows');

    var activities = [];
    var editingId = 0;
    var checkinActivity = null;
    var attendeeActivityId = 0;

    function sessionBadge(a) {
        if (a.activeSessionId) {
            return '<span class="badge open">进行中</span>' +
                '<div class="code-text">口令 ' + esc(a.signCode) + '</div>';
        }
        if (a.ended) {
            return '<span class="badge">已结束</span>';
        }
        return '<span class="badge">未发布</span>';
    }

    function renderActivities() {
        if (activities.length === 0) {
            activityRows.innerHTML = '<tr><td colspan="6">还没有发布过活动</td></tr>';
            return;
        }
        activityRows.innerHTML = activities.map(function (a) {
            var buttons = '<button class="btn small" data-act="attendees" data-id="' + a.id + '">名单</button>';
            if (a.activeSessionId) {
                buttons += '<button class="btn small" data-act="checkin" data-id="' + a.id + '">查看签到</button>';
            } else if (!a.ended) {
                buttons += '<button class="btn small primary" data-act="checkin" data-id="' + a.id + '">发布签到</button>';
            }
            buttons += '<button class="btn small" data-act="edit" data-id="' + a.id + '">编辑</button>';
            buttons += '<button class="btn small danger" data-act="delete" data-id="' + a.id + '">删除</button>';
            return '<tr>' +
                '<td class="wrap">' + esc(a.title) + '</td>' +
                '<td>' + esc(a.category) + '</td>' +
                '<td>' + formatTime(a.startTime) + ' 到 ' + formatTime(a.endTime) + '</td>' +
                '<td>' + a.signupCount + ' / ' + a.presentCount + '</td>' +
                '<td>' + sessionBadge(a) + '</td>' +
                '<td><div class="list-actions">' + buttons + '</div></td>' +
                '</tr>';
        }).join('');
    }

    function findActivity(id) {
        return activities.filter(function (a) {
            return a.id === id;
        })[0];
    }

    function fillForm(a) {
        editingId = a.id;
        fTitle.value = a.title;
        fCategory.value = a.category;
        fLocation.value = a.location;
        fCapacity.value = a.capacity;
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

    async function loadActivities() {
        var result = await apiGet('api/teacher/activities');
        if (result.status === 401 || result.status === 403) {
            location.replace('index.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            toast(result.body.message || '加载活动失败', true);
            return;
        }
        activities = result.body.data || [];
        renderActivities();
    }

    function openCheckin(a) {
        checkinActivity = a;
        checkinTitle.textContent = a.title + ' 的签到';
        checkinPanel.hidden = false;
        if (a.activeSessionId) {
            sessionInfo.hidden = false;
            checkinForm.hidden = true;
            sessionCode.textContent = a.signCode;
            sessionEnd.textContent = formatTime(a.activeSessionEnd);
        } else {
            sessionInfo.hidden = true;
            checkinForm.hidden = false;
            codeMode.value = 'random';
            fixedCode.value = '';
            fixedCodeField.hidden = true;
            minutes.value = 30;
        }
        checkinPanel.scrollIntoView({ behavior: 'smooth' });
    }

    async function openAttendees(a) {
        attendeeActivityId = a.id;
        attendeePanel.hidden = false;
        attendeeTitle.textContent = a.title + ' 的报名名单';
        await loadAttendees();
        attendeePanel.scrollIntoView({ behavior: 'smooth' });
    }

    async function loadAttendees() {
        var result = await apiGet('api/teacher/signups?activityId=' + attendeeActivityId);
        if (result.body.code !== 'SUCCESS') {
            attendeeRows.innerHTML = '<tr><td colspan="8">' + esc(result.body.message || '加载失败') + '</td></tr>';
            return;
        }
        renderAttendees(result.body.data || []);
    }

    function renderAttendees(list) {
        if (list.length === 0) {
            attendeeRows.innerHTML = '<tr><td colspan="8">还没有人报名</td></tr>';
            return;
        }
        attendeeRows.innerHTML = list.map(function (s) {
            var checkin = checkinText(s);
            var canCheckin = s.status === 'signed' && s.checkinStatus !== 'present';
            var action = canCheckin
                ? '<button class="btn small primary" data-act="manual" data-user="' + esc(s.username) + '">补签</button>'
                : '';
            var type = s.checkinType === 'code' ? '口令签到'
                : (s.checkinType === 'teacher' ? '老师补签' : (s.checkinType === 'admin' ? '管理员修改' : '-'));
            return '<tr>' +
                '<td>' + esc(s.realName) + '</td>' +
                '<td>' + esc(s.username) + '</td>' +
                '<td>' + formatTime(s.signTime) + '</td>' +
                '<td>' + (s.status === 'signed' ? '已报名' : '已取消') + '</td>' +
                '<td><span class="' + statusClass(checkin) + '">' + checkin + '</span></td>' +
                '<td>' + formatTime(s.checkinTime) + '</td>' +
                '<td>' + type + '</td>' +
                '<td>' + action + '</td>' +
                '</tr>';
        }).join('');
    }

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
        } else if (act === 'checkin') {
            openCheckin(a);
        } else if (act === 'attendees') {
            openAttendees(a);
        } else if (act === 'delete') {
            deleteActivity(a);
        }
    });

    async function deleteActivity(a) {
        if (!confirm('删除以后活动 报名记录 签到记录都会没有 确定删除「' + a.title + '」吗')) {
            return;
        }
        var result = await apiPost('api/teacher/activities', { action: 'delete', id: a.id });
        if (result.body.code === 'SUCCESS') {
            toast('活动已删除');
            if (attendeeActivityId === a.id) {
                attendeePanel.hidden = true;
            }
            loadActivities();
        } else {
            toast(result.body.message || '删除失败', true);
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
        var result = await apiPost('api/teacher/activities', data);
        submitBtn.disabled = false;
        if (result.body.code === 'SUCCESS') {
            toast(result.body.message);
            resetForm();
            loadActivities();
        } else {
            toast(result.body.message || '保存失败', true);
        }
    });

    codeMode.addEventListener('change', function () {
        fixedCodeField.hidden = codeMode.value !== 'fixed';
    });

    checkinForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        if (!checkinActivity) {
            return;
        }
        var code = fixedCode.value.trim();
        if (codeMode.value === 'fixed' && !/^\d{4}$/.test(code)) {
            toast('固定口令要填4位数字', true);
            return;
        }
        publishBtn.disabled = true;
        var result = await apiPost('api/teacher/checkin', {
            activityId: checkinActivity.id,
            mode: codeMode.value,
            code: code,
            minutes: minutes.value
        });
        publishBtn.disabled = false;
        if (result.body.code === 'SUCCESS') {
            toast('签到已发布 口令 ' + result.body.data.code);
            checkinPanel.hidden = true;
            loadActivities();
        } else {
            toast(result.body.message || '发布失败', true);
        }
    });

    attendeeRows.addEventListener('click', async function (event) {
        var btn = event.target.closest('button[data-act="manual"]');
        if (!btn) {
            return;
        }
        var username = btn.getAttribute('data-user');
        btn.disabled = true;
        var result = await apiPost('api/teacher/signups', {
            activityId: attendeeActivityId,
            username: username
        });
        if (result.body.code === 'SUCCESS') {
            toast('补签成功');
            loadAttendees();
            loadActivities();
        } else {
            toast(result.body.message || '补签失败', true);
            btn.disabled = false;
        }
    });

    cancelEditBtn.addEventListener('click', resetForm);
    document.getElementById('refreshBtn').addEventListener('click', loadActivities);
    document.getElementById('closeCheckinBtn').addEventListener('click', function () {
        checkinPanel.hidden = true;
    });
    document.getElementById('closeAttendeeBtn').addEventListener('click', function () {
        attendeePanel.hidden = true;
    });

    initPage('teacher').then(function (user) {
        if (user) {
            loadActivities();
        }
    });
})();
