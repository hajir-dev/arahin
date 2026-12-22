import { gettext } from 'i18n'

AppSettingsPage({
  build({ settingsStorage }) {
    return View({ style: { padding: '20px' } }, [
      Text({ paragraph: true }, [gettext('steps')]),
      TextInput({
        label: gettext('code'),
        value: settingsStorage.getItem('code') || '',
        onChange: (value) => settingsStorage.setItem('code', String(value).trim().toUpperCase()),
      }),
    ])
  },
})
